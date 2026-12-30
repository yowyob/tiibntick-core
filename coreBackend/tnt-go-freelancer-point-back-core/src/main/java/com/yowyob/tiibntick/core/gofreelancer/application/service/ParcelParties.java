package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryQueryUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointTeamRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IRelayStepCodeStore;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointTeamMember;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayStepCode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Who takes part in the life of a parcel, as accounts (D-270): the owner of the delivery need, the courier, the final
 * recipient when they have an account, and the counters of the relay points the parcel is bound for or sits in. Shared
 * by the parcel chat (who may talk to whom) and the sending of codes (who may hold which code).
 *
 * <p>A person is always a user id (the account), a counter is a relay point: its people are the owner of the point and
 * its active team. The recipient is found by the e-mail the sender typed: no account, no chat and no code to send.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ParcelParties {

    public static final String PARCEL_NOT_FOUND = "PARCEL_NOT_FOUND";
    public static final String NO_NEED = "PARCEL_WITHOUT_NEED";

    /** A relay counter: its point and the user ids of the people working on it. */
    public record Counter(GofpRelayPoint point, Set<UUID> staff) {
        public boolean answersTo(UUID idOrHubId) {
            return idOrHubId != null && (idOrHubId.equals(point.getId()) || idOrHubId.equals(point.getCoreRelayPointId()));
        }
    }

    /** Everyone of a parcel; {@code courierUserId} and {@code recipientUserId} are null until known. */
    public record Context(Delivery delivery, DeliveryNeed need, UUID ownerUserId, UUID courierUserId,
                          UUID recipientUserId, List<Counter> counters) {

        public UUID deliveryId() {
            return delivery.getId();
        }

        public Counter counter(UUID idOrHubId) {
            return counters.stream().filter(c -> c.answersTo(idOrHubId)).findFirst().orElse(null);
        }

        /** The counter of the relay point the sender chose to receive the parcel: the final guichet. */
        public Counter finalCounter() {
            UUID target = need.getTargetRelayPointId();
            return target == null ? null : counter(target);
        }
    }

    private final DeliveryRepository deliveries;
    private final IDeliveryNeedRepository needs;
    private final GofpFreelancerRepository freelancers;
    private final GofpUserRepository users;
    private final GofpRelayPointRepository relayPoints;
    private final GofpRelayPointTeamRepository team;
    private final IRelayStepCodeStore stepCodes;
    private final DeliveryQueryUseCase deliveryQuery;

    /** The parcel by delivery id only (the canonical id of the chat context). */
    public Mono<Context> ofDelivery(UUID deliveryId) {
        return deliveries.findById(deliveryId).switchIfEmpty(notFound(deliveryId)).flatMap(this::context);
    }

    /** The parcel by delivery id, delivery-need id, announcement id or parcel id (what the apps hold). */
    public Mono<Context> ofAnyId(UUID id) {
        return deliveries.findById(id)
                .switchIfEmpty(Mono.defer(() -> deliveries.findByDeliveryNeedId(id)))
                .switchIfEmpty(Mono.defer(() -> deliveries.findByAnnouncementId(id)))
                .switchIfEmpty(Mono.defer(() -> deliveries.findByParcelId(id)))
                .switchIfEmpty(notFound(id))
                .flatMap(this::context);
    }

    private static <T> Mono<T> notFound(UUID id) {
        return Mono.error(() -> new CodedStatusException(HttpStatus.NOT_FOUND, PARCEL_NOT_FOUND,
                "Aucun colis ni livraison pour " + id));
    }

    private Mono<Context> context(Delivery delivery) {
        if (delivery.getDeliveryNeedId() == null) {
            return Mono.error(new CodedStatusException(HttpStatus.CONFLICT, NO_NEED,
                    "Cette livraison ne vient pas d'un besoin de livraison : la messagerie du colis n'est pas disponible"));
        }
        return needs.findById(delivery.getDeliveryNeedId())
                .switchIfEmpty(Mono.error(() -> new CodedStatusException(HttpStatus.CONFLICT, NO_NEED,
                        "Besoin de livraison introuvable pour " + delivery.getId())))
                .flatMap(need -> Mono.zip(
                                courierUser(delivery).map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty()),
                                recipientUser(need).map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty()),
                                counters(delivery, need))
                        .map(t -> new Context(delivery, need, need.getUserId(), t.getT1().orElse(null),
                                t.getT2().orElse(null), t.getT3())));
    }

    /** The account of the courier: the one stored on the delivery, else the owner of the elected freelancer profile. */
    private Mono<UUID> courierUser(Delivery delivery) {
        if (delivery.getDriverUserId() != null) {
            return Mono.just(delivery.getDriverUserId());
        }
        UUID id = delivery.getFreelancerId();
        if (id == null) {
            return Mono.empty();
        }
        return freelancers.findByCoreFreelancerId(id)
                .switchIfEmpty(Mono.defer(() -> freelancers.findById(id)))
                .map(GofpFreelancer::getCoreUserId)
                .switchIfEmpty(Mono.defer(() -> deliveryQuery.resolveActorIdForDeliveryPerson(
                                TenantContextHolder.marketTenant(), id)
                        .onErrorResume(e -> {
                            log.debug("Courier account of {} unknown: {}", id, e.getMessage());
                            return Mono.empty();
                        })));
    }

    /**
     * The account that receives the parcel (D-314): the one the sender chose (mode ACCOUNT), else the one whose e-mail
     * or phone is the one typed (D-315 Q6: as soon as either matches). Modes where the sender keeps everything have
     * no recipient account, and the sender is never his own recipient.
     */
    private Mono<UUID> recipientUser(DeliveryNeed need) {
        return recipientAccountOf(need);
    }

    /** The account that receives the parcel of this need, when there is one other than the sender. */
    public Mono<UUID> recipientAccountOf(DeliveryNeed need) {
        com.yowyob.tiibntick.core.gofreelancer.domain.model.RecipientMode mode = need.mode();
        switch (mode) {
            case SELF, NO_CONTACT, SURPRISE_SILENT, SURPRISE_DISCREET -> {
                return Mono.empty();
            }
            case ACCOUNT -> {
                return Mono.justOrEmpty(need.getRecipientUserId()).filter(id -> !id.equals(need.getUserId()));
            }
            default -> { }
        }
        String email = need.getRecipientEmail();
        Mono<UUID> byEmail = email == null || email.isBlank() ? Mono.empty()
                : users.findByEmailIgnoreCase(email.strip()).mapNotNull(u -> u.getCoreUserId());
        String phone = need.getRecipientPhone();
        Mono<UUID> byPhone = phone == null || phone.isBlank() ? Mono.empty()
                : users.findByPhone(phone).mapNotNull(u -> u.getCoreUserId());
        return byEmail.switchIfEmpty(Mono.defer(() -> byPhone)).filter(id -> !id.equals(need.getUserId()));
    }

    /** The relay points the parcel is bound for or holds a step code at, with the people at their counter. */
    private Mono<List<Counter>> counters(Delivery delivery, DeliveryNeed need) {
        List<Mono<GofpRelayPoint>> points = new ArrayList<>();
        if (need.getTargetRelayPointId() != null) {
            points.add(resolve(need.getTargetRelayPointId()));
        }
        for (RelayStepCode.Kind kind : RelayStepCode.Kind.values()) {
            points.add(stepCodes.findOpen(delivery.getId(), kind).flatMap(c -> resolve(c.relayPointId())));
        }
        return Flux.merge(points).distinct(GofpRelayPoint::getId)
                .concatMap(rp -> staff(rp).map(staff -> new Counter(rp, staff)))
                .collectList();
    }

    private Mono<GofpRelayPoint> resolve(UUID idOrHubId) {
        return relayPoints.findById(idOrHubId).switchIfEmpty(Mono.defer(() -> relayPoints.findByCoreRelayPointId(idOrHubId)));
    }

    private Mono<Set<UUID>> staff(GofpRelayPoint rp) {
        Mono<Set<UUID>> owner = rp.getCoreFreelancerId() == null ? Mono.just(Set.<UUID>of())
                : freelancers.findByCoreFreelancerId(rp.getCoreFreelancerId())
                        .mapNotNull(GofpFreelancer::getCoreUserId).map(Set::of).defaultIfEmpty(Set.of());
        Mono<Set<UUID>> members = team.findActiveByRelayPointId(rp.getId())
                .map(GofpRelayPointTeamMember::getUserId).collect(HashSet<UUID>::new, Set::add).map(s -> (Set<UUID>) s);
        return Mono.zip(owner, members).map(t -> {
            Set<UUID> all = new HashSet<>(t.getT1());
            all.addAll(t.getT2());
            return all;
        });
    }
}
