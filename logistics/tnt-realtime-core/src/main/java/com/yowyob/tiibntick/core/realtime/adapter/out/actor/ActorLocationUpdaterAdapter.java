package com.yowyob.tiibntick.core.realtime.adapter.out.actor;

import com.yowyob.tiibntick.core.actor.application.command.UpdateActorLocationCommand;
import com.yowyob.tiibntick.core.actor.application.port.in.IUpdateActorLocationUseCase;
import com.yowyob.tiibntick.core.actor.domain.model.ActorType;
import com.yowyob.tiibntick.core.actor.domain.model.LocationSource;
import com.yowyob.tiibntick.core.realtime.application.port.out.IActorLocationUpdater;
import com.yowyob.tiibntick.core.realtime.domain.model.GeoCoordinates;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Outbound adapter implementing {@link IActorLocationUpdater}: a GPS ping becomes the last known position of the
 * courier's profiles in {@code tnt-actor-core}, through its own use case (same JVM, layer L3 depends down on L2).
 *
 * <p>The ping does not say which profile it belongs to, and a courier may hold both a deliverer and a freelancer
 * profile (one account, two modes): both are updated, and a profile that does not exist is simply skipped by the
 * use case. Best effort — a failure here never blocks the GPS pipeline, but it is logged as a failure (audit
 * 2026-12-25, BOOT-017: the previous adapter only logged "dispatched" and updated nothing).</p>
 *
 * @author MANFOUO Braun
 */
@Component
public class ActorLocationUpdaterAdapter implements IActorLocationUpdater {

    private static final Logger log = LoggerFactory.getLogger(ActorLocationUpdaterAdapter.class);

    private final IUpdateActorLocationUseCase updateLocation;

    public ActorLocationUpdaterAdapter(IUpdateActorLocationUseCase updateLocation) {
        this.updateLocation = updateLocation;
    }

    @Override
    public Mono<Void> updateLocation(String actorId, String tenantId, GeoCoordinates coordinates) {
        if (!coordinates.isValid()) {
            log.warn("Skipping actor location update — invalid coordinates for actor {}", actorId);
            return Mono.empty();
        }
        final UUID actor;
        final UUID tenant;
        try {
            actor = UUID.fromString(actorId);
            tenant = UUID.fromString(tenantId);
        } catch (IllegalArgumentException | NullPointerException ex) {
            log.warn("Skipping actor location update — actor '{}' or tenant '{}' is not an identifier", actorId, tenantId);
            return Mono.empty();
        }
        return Mono.defer(() -> send(tenant, actor, ActorType.PERMANENT_DELIVERER, coordinates)
                        .then(Mono.defer(() -> send(tenant, actor, ActorType.FREELANCER, coordinates))))
                .onErrorResume(ex -> {
                    log.warn("Actor location update failed for actor {}: {}", actorId, ex.toString());
                    return Mono.empty();
                });
    }

    private Mono<Void> send(UUID tenant, UUID actor, ActorType type, GeoCoordinates c) {
        return updateLocation.updateLocation(new UpdateActorLocationCommand(
                tenant, actor, type, c.latitude(), c.longitude(), null, LocationSource.GPS));
    }
}
