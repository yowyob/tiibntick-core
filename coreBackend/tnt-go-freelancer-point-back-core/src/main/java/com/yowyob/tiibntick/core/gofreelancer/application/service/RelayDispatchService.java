package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.DeliveryNeedRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.DeliveryNeedResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.DeliveryNeedUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointShipmentRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointTeamRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointShipment;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointTeamMember;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.freelancer.FreelancerStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * D-423 — a counter shipment handed <b>directly</b> to one of the relay point's own drivers: the shipment is created for the
 * owner, linked to the point, and the chosen driver is elected at once (the delivery exists and the driver is told; no
 * application, no invitation). Only the point's active drivers (team role {@code RELAY_POINT_DRIVER}, fleet drivers
 * included) can be dispatched, and only when available: not paused, not already on a delivery.
 */
@Service
@RequiredArgsConstructor
public class RelayDispatchService {

    public static final String AVAILABLE = "AVAILABLE";
    public static final String BUSY = "BUSY";
    public static final String PAUSED = "PAUSED";

    /** A driver of the point, as the counter sees them: no phone, no e-mail. */
    public record DispatchDriver(UUID id, String firstName, String lastName, Double rating, Integer totalDeliveries,
                                 String availability) {}

    private final RelayPointAccessGuard guard;
    private final GofpRelayPointTeamRepository team;
    private final GofpFreelancerRepository freelancers;
    private final GofpUserRepository users;
    private final DeliveryRepository deliveries;
    private final DeliveryNeedUseCase deliveryNeeds;
    private final GofpRelayPointShipmentRepository links;

    private static final Predicate<RelayPointAccessGuard.Authority> CAN_DISPATCH =
            a -> a.hasPermission("relay-point-shipment", "create") && a.hasPermission("relay-point-shipment", "select");

    private record Scope(GofpRelayPoint point, UUID owner) {}

    private Mono<Scope> scope(TntSecurityContext ctx) {
        return guard.currentWith(ctx, CAN_DISPATCH)
                .switchIfEmpty(Mono.error(com.yowyob.tiibntick.core.gofreelancer.domain.exception.RelayTeamException.noRelayPoint()))
                .flatMap(rp -> guard.ownerUserId(rp).map(owner -> new Scope(rp, owner)));
    }

    /** The drivers of the caller's current point with their availability (the ones to dispatch are {@code AVAILABLE}). */
    public Flux<DispatchDriver> drivers(TntSecurityContext ctx) {
        return scope(ctx).flatMapMany(s -> driversOf(s.point()));
    }

    private Flux<DispatchDriver> driversOf(GofpRelayPoint rp) {
        return team.findActiveByRelayPointId(rp.getId())
                .filter(m -> "RELAY_POINT_DRIVER".equals(m.getRoleCode()))
                .map(GofpRelayPointTeamMember::getUserId).distinct()
                .concatMap(userId -> freelancers.findByCoreUserId(userId)
                        .filter(f -> f.getStatus() == FreelancerStatus.APPROVED && Boolean.TRUE.equals(f.getIsActive()))
                        .flatMap(f -> availabilityOf(f).flatMap(state -> users.findByCoreUserId(userId)
                                .map(u -> new DispatchDriver(f.getId(), u.getFirstName(), u.getLastName(), f.getRating(),
                                        f.getTotalDeliveries(), state))
                                .defaultIfEmpty(new DispatchDriver(f.getId(), null, null, f.getRating(),
                                        f.getTotalDeliveries(), state)))));
    }

    private Mono<String> availabilityOf(GofpFreelancer f) {
        if (f.isPaused()) {
            return Mono.just(PAUSED);
        }
        List<UUID> ids = new ArrayList<>();
        ids.add(f.getId());
        if (f.getCoreFreelancerId() != null) ids.add(f.getCoreFreelancerId());
        return deliveries.countUnfinishedByFreelancerIds(ids).defaultIfEmpty(0L)
                .map(n -> n > 0 ? BUSY : AVAILABLE);
    }

    /**
     * Creates the shipment for the owner, links it to the point, then elects the driver. The driver is checked <em>before</em>
     * anything is created (a refused dispatch leaves nothing behind); if the election itself fails afterwards, the shipment
     * stays, open to applications, and the error is returned.
     */
    public Mono<DeliveryNeedResponseDTO> createAndDispatch(TntSecurityContext ctx, DeliveryNeedRequestDTO request,
                                                           UUID driverId) {
        if (driverId == null) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "driverId is required"));
        }
        return scope(ctx).flatMap(s -> driversOf(s.point()).filter(d -> driverId.equals(d.id())).next()
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "This courier is not a driver of this relay point")))
                .flatMap(d -> AVAILABLE.equals(d.availability()) ? Mono.just(d)
                        : Mono.<DispatchDriver>error(new ResponseStatusException(HttpStatus.CONFLICT,
                                PAUSED.equals(d.availability()) ? "This driver paused their availability"
                                        : "This driver is on another delivery")))
                .then(Mono.defer(() -> deliveryNeeds.createDeliveryNeed(request, s.owner())))
                .flatMap(created -> link(s, ctx, created)
                        .then(Mono.defer(() -> deliveryNeeds.dispatchFreelancer(created.getId(), driverId, s.owner())))));
    }

    private Mono<GofpRelayPointShipment> link(Scope s, TntSecurityContext ctx, DeliveryNeedResponseDTO created) {
        if (created.getAnnouncementId() == null) {
            return Mono.empty();
        }
        return links.save(GofpRelayPointShipment.builder().relayPointId(s.point().getId())
                .announcementId(created.getAnnouncementId()).needId(created.getId())
                .createdBy(ctx == null ? null : ctx.userId()).createdAt(Instant.now()).build());
    }
}
