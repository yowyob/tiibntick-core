package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.AwardNodeReputationUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.ConfirmNetworkAlertUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.ModerateNetworkAlertUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryNetworkAlertsUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.ReportNetworkAlertUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.ResolveNetworkAlertUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.command.ReportNetworkAlertCommand;
import com.yowyob.tiibntick.core.linkback.application.port.out.ILinkTileEventPublisher;
import com.yowyob.tiibntick.core.linkback.application.port.out.NetworkAlertRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.StandingHoldRepository;
import com.yowyob.tiibntick.core.linkback.domain.exception.NetworkAlertDomainException;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkAlert;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Genuinely new Link business logic — no equivalent exists in L2-L5 for
 * community-reported network alerts, so this is real domain orchestration,
 * not a thin pass-through.
 *
 * @author Dilane PAFE
 */
@Service
@RequiredArgsConstructor
public class NetworkAlertApplicationService implements
        ReportNetworkAlertUseCase, ConfirmNetworkAlertUseCase,
        ResolveNetworkAlertUseCase, QueryNetworkAlertsUseCase, ModerateNetworkAlertUseCase {

    private final NetworkAlertRepository repository;
    private final AwardNodeReputationUseCase reputationUseCase;
    private final ILinkTileEventPublisher tilePublisher;
    private final StandingHoldRepository holds;

    @Override
    public Mono<NetworkAlert> report(ReportNetworkAlertCommand command) {
        NetworkAlert alert = NetworkAlert.report(
                command.tenantId(), command.reporterId(), command.type(),
                command.description(), command.location(), command.severity());
        return repository.save(alert)
                .flatMap(saved -> tilePublisher.publishAlertReported(saved).thenReturn(saved));
    }

    @Override
    public Mono<NetworkAlert> confirm(UUID tenantId, UUID actorId, UUID alertId) {
        return findOrError(tenantId, alertId)
                // An alert masked by a sanction of its reporter (D-320) reads as missing.
                .flatMap(alert -> holds.isHeld(alert.getReporterId()).flatMap(held -> held
                        ? Mono.<NetworkAlert>error(new NetworkAlertDomainException("Alert not found: " + alertId))
                        : Mono.just(alert)))
                .flatMap(alert -> {
                    // Refuses the reporter and the expired before anything is written or counted.
                    alert.assertConfirmableBy(actorId, Instant.now());
                    return repository.addConfirmation(tenantId, alertId, actorId)
                            .flatMap(added -> {
                                if (!added) {
                                    return Mono.error(new NetworkAlertDomainException(
                                            "You already confirmed this alert"));
                                }
                                alert.confirmBy(actorId, Instant.now());
                                return repository.save(alert);
                            });
                })
                // Community-validated report → the reporter's node (if any) earns trust.
                // A no-op when the reporter has no registered NetworkNode yet.
                .flatMap(saved -> reputationUseCase
                        .awardTrust(tenantId, saved.getReporterId(), 1.0)
                        .thenReturn(saved));
    }

    @Override
    public Mono<NetworkAlert> resolve(UUID tenantId, UUID actorId, UUID alertId) {
        return findOrError(tenantId, alertId)
                .flatMap(alert -> {
                    alert.resolveBy(actorId);
                    return repository.save(alert);
                })
                .flatMap(saved -> tilePublisher.publishAlertResolved(saved).thenReturn(saved));
    }

    @Override
    public Mono<NetworkAlert> archive(UUID tenantId, UUID administratorId, UUID alertId, String reason) {
        return findOrError(tenantId, alertId)
                .flatMap(alert -> {
                    alert.archive(administratorId, reason);
                    return repository.save(alert);
                })
                .flatMap(saved -> tilePublisher.publishAlertResolved(saved).thenReturn(saved));
    }

    @Override
    public Mono<Long> expireDueAlerts(Instant now) {
        return repository.findActiveDueForExpiry(now)
                .concatMap(alert -> {
                    alert.expire();
                    return repository.save(alert)
                            .flatMap(saved -> tilePublisher.publishAlertResolved(saved).thenReturn(saved));
                })
                .count();
    }

    @Override
    public Mono<NetworkAlert> findById(UUID tenantId, UUID alertId) {
        return repository.findById(tenantId, alertId);
    }

    @Override
    public Flux<NetworkAlert> findActiveNearby(UUID tenantId, GeoPoint center, double radiusKm) {
        // Bounding box is a cheap DB-side pre-filter (a superset of the circle); the exact
        // haversine check below only runs on that narrowed candidate set, not the whole tenant.
        double latDelta = radiusKm / 111.0;
        double lngDelta = radiusKm / (111.0 * Math.cos(Math.toRadians(center.latitude())));
        return repository.findActiveWithinBoundingBox(tenantId,
                        center.latitude() - latDelta, center.latitude() + latDelta,
                        center.longitude() - lngDelta, center.longitude() + lngDelta)
                .filter(alert -> alert.getLocation().haversineDistanceTo(center) <= radiusKm);
    }

    @Override
    public Flux<NetworkAlert> findActiveWithinBox(UUID tenantId, double minLat, double minLng, double maxLat, double maxLng) {
        return repository.findActiveWithinBoundingBox(tenantId, minLat, maxLat, minLng, maxLng);
    }

    private Mono<NetworkAlert> findOrError(UUID tenantId, UUID alertId) {
        return repository.findById(tenantId, alertId)
                .switchIfEmpty(Mono.error(new NetworkAlertDomainException("Alert not found: " + alertId)));
    }
}
