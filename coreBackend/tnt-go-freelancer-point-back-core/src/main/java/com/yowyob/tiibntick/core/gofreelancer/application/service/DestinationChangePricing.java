package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.auth.application.port.out.IParcelRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.model.DestinationChangeRules;
import com.yowyob.tiibntick.core.geo.application.port.out.IRoadRouteEstimator;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.FreelancerPriceQuoteUseCase;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

/**
 * The fee of a change of place after the pickup (D-342): not a fixed amount, but the price of the kilometres the detour
 * adds, on the elected courier's own price grid, multiplied by the state of the road, never below a minimum once there
 * is a detour.
 *
 * <ul>
 *   <li><b>Kilometres added</b> = road distance (routing service) from the courier's position to the <em>new</em> place
 *       minus the one to the <em>old</em> place, never negative.</li>
 *   <li><b>Price of those kilometres</b> = price(added km) − price(0 km) on the courier's grid, so the fixed part of the
 *       grid is not charged a second time.</li>
 *   <li><b>State of the road</b> = duration given by the routing service for the new road ÷ duration at the reference
 *       speed, between 1 and the ceiling the administrator set.</li>
 * </ul>
 * Without the routing service there is no fee: the call fails ({@code 503 ROUTE_UNAVAILABLE}) rather than guess.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DestinationChangePricing {

    public static final String ROUTE_UNAVAILABLE = "ROUTE_UNAVAILABLE";
    private static final BigDecimal ROUNDING_STEP = BigDecimal.TEN;

    private final ObjectProvider<IRoadRouteEstimator> routes;
    private final FreelancerPriceQuoteUseCase prices;
    private final ObjectProvider<IParcelRulesPolicy> rules;

    /** What the detour costs. */
    public record Fee(BigDecimal extraKm, BigDecimal roadFactor, BigDecimal amount, String currency, String breakdown) { }

    /**
     * @param courierIds identities under which the courier's price grid may be stored (profile, user, wire id)
     * @param vehicleType the courier's vehicle, for the platform grid when they have no policy of their own
     * @param mode        {@code MOTORCYCLE}, {@code CAR}, {@code BICYCLE} or {@code PEDESTRIAN}
     */
    public Mono<Fee> price(UUID tenantId, List<UUID> courierIds, String vehicleType, String mode, GeoPoint courier,
                           GeoPoint oldPlace, GeoPoint newPlace) {
        IRoadRouteEstimator estimator = routes.getIfAvailable();
        if (estimator == null) {
            return Mono.error(unavailable("Le service d'itinéraire n'est pas disponible"));
        }
        IParcelRulesPolicy policy = rules.getIfAvailable();
        Mono<DestinationChangeRules> rulesMono = policy == null ? Mono.just(DestinationChangeRules.defaults())
                : policy.destinationChangeRulesOf(tenantId).onErrorReturn(DestinationChangeRules.defaults());
        return Mono.zip(rulesMono, estimator.estimate(courier, oldPlace, mode), estimator.estimate(courier, newPlace, mode))
                .onErrorMap(e -> !(e instanceof CodedStatusException), e -> {
                    log.warn("Route for a change of place failed: {}", e.getMessage());
                    return unavailable("L'itinéraire vers le nouveau lieu n'a pas pu être calculé");
                })
                .flatMap(t -> {
                    DestinationChangeRules r = t.getT1();
                    BigDecimal extra = BigDecimal.valueOf(t.getT3().distanceKm() - t.getT2().distanceKm())
                            .max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
                    BigDecimal factor = roadFactor(t.getT3(), r);
                    if (extra.signum() == 0) {
                        return Mono.just(new Fee(extra, factor, BigDecimal.ZERO.setScale(2), "XAF",
                                "Pas de kilomètre en plus : aucun frais"));
                    }
                    return gridPrice(courierIds, vehicleType, extra.doubleValue()).map(grid -> {
                        BigDecimal raw = grid.amount().multiply(factor);
                        BigDecimal fee = raw.max(r.minimumFee()).divide(ROUNDING_STEP, 0, RoundingMode.HALF_UP)
                                .multiply(ROUNDING_STEP).setScale(2);
                        String why = extra.toPlainString() + " km en plus : " + grid.amount().stripTrailingZeros().toPlainString()
                                + " " + grid.currency() + " × route " + factor.toPlainString()
                                + (raw.compareTo(r.minimumFee()) < 0 ? " (minimum " + r.minimumFee().stripTrailingZeros().toPlainString() + ")" : "")
                                + " = " + fee.stripTrailingZeros().toPlainString() + " " + grid.currency();
                        return new Fee(extra, factor, fee, grid.currency(), why);
                    });
                });
    }

    /** Duration given by the routing service ÷ duration at the reference speed, between 1 and the ceiling. */
    static BigDecimal roadFactor(IRoadRouteEstimator.RouteEstimate route, DestinationChangeRules r) {
        double freeFlowSeconds = route.distanceKm() / Math.max(1, r.referenceSpeedKmh()) * 3600.0;
        double raw = freeFlowSeconds <= 0 ? 1.0 : route.durationSeconds() / freeFlowSeconds;
        BigDecimal factor = BigDecimal.valueOf(raw).setScale(2, RoundingMode.HALF_UP);
        return factor.max(BigDecimal.ONE).min(r.maxRoadFactor()).setScale(2, RoundingMode.HALF_UP);
    }

    private record Grid(BigDecimal amount, String currency) { }

    /** price(added km) − price(0 km) on the courier's grid, never negative. */
    private Mono<Grid> gridPrice(List<UUID> courierIds, String vehicleType, double km) {
        var withKm = FreelancerPriceQuoteUseCase.QuoteInput.of(km, 1.0, 0.0, false, false);
        var noKm = FreelancerPriceQuoteUseCase.QuoteInput.of(0.0, 1.0, 0.0, false, false);
        return Mono.zip(prices.quote(courierIds, withKm, vehicleType), prices.quote(courierIds, noKm, vehicleType))
                .map(t -> new Grid(BigDecimal.valueOf(t.getT1().totalPrice() - t.getT2().totalPrice())
                        .max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP), t.getT1().currency()))
                .onErrorMap(e -> !(e instanceof CodedStatusException), e -> {
                    log.warn("Courier price grid unreadable for a change of place: {}", e.getMessage());
                    return new CodedStatusException(HttpStatus.SERVICE_UNAVAILABLE, "PRICE_UNAVAILABLE",
                            "Le tarif du livreur n'a pas pu être calculé");
                });
    }

    private static CodedStatusException unavailable(String message) {
        return new CodedStatusException(HttpStatus.SERVICE_UNAVAILABLE, ROUTE_UNAVAILABLE, message);
    }
}
