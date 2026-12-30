package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.auth.application.port.out.IParcelRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.model.DestinationChangeRules;
import com.yowyob.tiibntick.core.geo.application.port.out.IRoadRouteEstimator;
import com.yowyob.tiibntick.core.geo.application.port.out.IRoadRouteEstimator.RouteEstimate;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.FreelancerPriceQuoteUseCase;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("The fee of a change of place: kilometres added × the courier's grid × the state of the road (D-342)")
class DestinationChangePricingTest {

    private static final GeoPoint COURIER = GeoPoint.of(3.85, 11.50), OLD = GeoPoint.of(3.87, 11.52), NEW = GeoPoint.of(3.95, 11.60);
    private final IRoadRouteEstimator estimator = mock(IRoadRouteEstimator.class);
    private final FreelancerPriceQuoteUseCase prices = mock(FreelancerPriceQuoteUseCase.class);
    private final IParcelRulesPolicy policy = mock(IParcelRulesPolicy.class);
    @SuppressWarnings("unchecked") private final ObjectProvider<IRoadRouteEstimator> routes = mock(ObjectProvider.class);
    @SuppressWarnings("unchecked") private final ObjectProvider<IParcelRulesPolicy> rules = mock(ObjectProvider.class);
    private final DestinationChangePricing pricing = new DestinationChangePricing(routes, prices, rules);
    private final UUID tenant = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        when(routes.getIfAvailable()).thenReturn(estimator);
        when(rules.getIfAvailable()).thenReturn(policy);
        when(policy.destinationChangeRulesOf(any())).thenReturn(Mono.just(DestinationChangeRules.defaults()));
    }

    private void routeKm(double oldKm, long oldSeconds, double newKm, long newSeconds) {
        when(estimator.estimate(COURIER, OLD, "MOTORCYCLE")).thenReturn(Mono.just(new RouteEstimate(oldKm, oldSeconds)));
        when(estimator.estimate(COURIER, NEW, "MOTORCYCLE")).thenReturn(Mono.just(new RouteEstimate(newKm, newSeconds)));
    }

    private void grid(double withKm, double noKm) {
        when(prices.quote(anyList(), any(), anyString())).thenAnswer(i -> {
            FreelancerPriceQuoteUseCase.QuoteInput in = i.getArgument(1);
            return Mono.just(new FreelancerPriceQuoteUseCase.Quote(in.distanceKm() > 0 ? withKm : noKm, "XAF", "x", "POLICY", null));
        });
    }

    private DestinationChangePricing.Fee fee() {
        return pricing.price(tenant, List.of(UUID.randomUUID()), "moto", "MOTORCYCLE", COURIER, OLD, NEW).block();
    }

    @Test
    @DisplayName("3 km more, a road at 1.5 of its free flow: the price of those 3 km on the courier's grid × 1.5")
    void dynamicFee() {
        routeKm(10, 1200, 13, 2340);          // 13 km at 30 km/h = 1560 s; 2340 / 1560 = 1.5
        grid(800, 500);                       // 3 km cost 300 on the grid, the fixed part (500) is not charged again
        var f = fee();
        assertThat(f.extraKm()).isEqualByComparingTo("3.00");
        assertThat(f.roadFactor()).isEqualByComparingTo("1.50");
        assertThat(f.amount()).isEqualByComparingTo("450");
        assertThat(f.currency()).isEqualTo("XAF");
        assertThat(f.breakdown()).contains("3.00 km").contains("× route 1.50").contains("450");
    }

    @Test
    @DisplayName("a jammed road is capped by the administrator's ceiling; a free road never lowers the price (factor ≥ 1)")
    void roadFactorIsBounded() {
        routeKm(10, 1200, 13, 20_000);        // would be ×12.8
        grid(800, 500);
        assertThat(fee().roadFactor()).isEqualByComparingTo("2.00");
        assertThat(fee().amount()).isEqualByComparingTo("600");
        routeKm(10, 1200, 13, 600);           // faster than the reference speed
        assertThat(fee().roadFactor()).isEqualByComparingTo("1.00");
        assertThat(fee().amount()).isEqualByComparingTo("300");
    }

    @Test
    @DisplayName("a detour is never cheaper than the minimum; a place no farther costs nothing and asks no price")
    void minimumAndNoDetour() {
        routeKm(10, 1200, 10.5, 1260);        // 0.5 km more, factor 1.0
        grid(520, 500);                       // the grid says 20
        assertThat(fee().amount()).isEqualByComparingTo("200");
        routeKm(10, 1200, 8, 960);            // closer
        var none = fee();
        assertThat(none.extraKm()).isEqualByComparingTo("0");
        assertThat(none.amount()).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("the administrator's rules apply: another reference speed, ceiling and minimum")
    void rulesAreTheAdministrators() {
        when(policy.destinationChangeRulesOf(any())).thenReturn(Mono.just(
                new DestinationChangeRules(60, new BigDecimal("1.20"), new BigDecimal("1000"), 15)));
        routeKm(10, 1200, 13, 2340);          // free flow at 60 km/h = 780 s; 3 → capped at 1.2
        grid(800, 500);
        var f = fee();
        assertThat(f.roadFactor()).isEqualByComparingTo("1.20");
        assertThat(f.amount()).isEqualByComparingTo("1000");   // 300 × 1.2 = 360 → minimum 1000
    }

    @Test
    @DisplayName("without the routing service, or when it fails, there is no fee: 503 ROUTE_UNAVAILABLE, never a guess")
    void noRouteNoFee() {
        when(routes.getIfAvailable()).thenReturn(null);
        assertThatThrownBy(this::fee).isInstanceOf(CodedStatusException.class)
                .satisfies(e -> assertThat(((CodedStatusException) e).getCode()).isEqualTo("ROUTE_UNAVAILABLE"));
        when(routes.getIfAvailable()).thenReturn(estimator);
        when(estimator.estimate(any(), any(), anyString())).thenReturn(Mono.error(new IllegalStateException("MAAS down")));
        assertThatThrownBy(this::fee).isInstanceOf(CodedStatusException.class)
                .satisfies(e -> assertThat(((CodedStatusException) e).getCode()).isEqualTo("ROUTE_UNAVAILABLE"));
        verify(prices, never()).quote(anyList(), any(), anyString());
    }

    @Test
    @DisplayName("the vehicle gives the way of travelling: moto, bicycle, car")
    void mode() {
        assertThat(DestinationChangeService.modeOf("moto")).isEqualTo("MOTORCYCLE");
        assertThat(DestinationChangeService.modeOf("tricycle")).isEqualTo("MOTORCYCLE");
        assertThat(DestinationChangeService.modeOf("BIKE")).isEqualTo("BICYCLE");
        assertThat(DestinationChangeService.modeOf("taxi")).isEqualTo("CAR");
        assertThat(DestinationChangeService.modeOf("camion")).isEqualTo("CAR");
        assertThat(DestinationChangeService.modeOf(null)).isEqualTo("MOTORCYCLE");
    }
}
