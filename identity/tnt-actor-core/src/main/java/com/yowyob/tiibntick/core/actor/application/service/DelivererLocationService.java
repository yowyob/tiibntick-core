package com.yowyob.tiibntick.core.actor.application.service;

import com.yowyob.tiibntick.core.actor.application.command.UpdateActorLocationCommand;
import com.yowyob.tiibntick.core.actor.application.port.in.IGetAvailableDeliverersNearUseCase;
import com.yowyob.tiibntick.core.actor.application.port.in.IUpdateActorLocationUseCase;
import com.yowyob.tiibntick.core.actor.application.port.out.IActorEventPublisher;
import com.yowyob.tiibntick.core.actor.application.port.out.IDelivererRepository;
import com.yowyob.tiibntick.core.actor.application.port.out.IFreelancerRepository;
import com.yowyob.tiibntick.core.actor.domain.event.ActorLocationUpdatedEvent;
import com.yowyob.tiibntick.core.actor.domain.model.ActorLocation;
import com.yowyob.tiibntick.core.actor.domain.model.ActorType;
import com.yowyob.tiibntick.core.actor.domain.model.DelivererProfile;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Objects;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DelivererLocationService implements IUpdateActorLocationUseCase, IGetAvailableDeliverersNearUseCase {

    private final IDelivererRepository delivererRepository;
    private final IFreelancerRepository freelancerRepository;
    private final IActorEventPublisher eventPublisher;

    public DelivererLocationService(IDelivererRepository delivererRepository,
                                     IFreelancerRepository freelancerRepository,
                                     IActorEventPublisher eventPublisher) {
        this.delivererRepository = delivererRepository;
        this.freelancerRepository = freelancerRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public Mono<Void> updateLocation(UpdateActorLocationCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        ActorLocation newLocation = ActorLocation.of(
                command.latitude(), command.longitude(), command.accuracy(),
                java.time.Instant.now(), command.source());

        // The event is published only when a profile of that type exists for the actor: a courier holding a single
        // profile must not announce a position for the profile type it does not have (audit 2026-12-25, BOOT-017).
        Mono<Boolean> updated = command.actorType() == ActorType.FREELANCER
                ? freelancerRepository.updateLocation(command.tenantId(), command.actorId(), newLocation)
                : delivererRepository.updateLocation(command.tenantId(), command.actorId(), newLocation);

        return updated.flatMap(found -> {
            if (!found) {
                return Mono.<Void>empty();
            }
            ActorLocationUpdatedEvent event = ActorLocationUpdatedEvent.of(
                    command.actorId(), command.tenantId(), command.actorType().name(),
                    command.latitude(), command.longitude(), command.accuracy(), command.source().name());
            return eventPublisher.publishLocationUpdated(event);
        });
    }

    @Override
    public Flux<DelivererProfile> findAvailableNear(UUID tenantId, double latitude, double longitude,
                                                     double radiusKm, double minCapacityKg) {
        return delivererRepository.findAvailableNear(tenantId, latitude, longitude, radiusKm, minCapacityKg);
    }
}
