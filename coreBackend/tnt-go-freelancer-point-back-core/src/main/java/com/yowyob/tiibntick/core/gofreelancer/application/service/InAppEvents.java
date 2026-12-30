package com.yowyob.tiibntick.core.gofreelancer.application.service;

import static com.yowyob.tiibntick.core.gofreelancer.application.service.InAppNotificationService.params;

import com.yowyob.tiibntick.core.gofreelancer.application.port.in.AddressUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IAnnouncementRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.NeedInvitation;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.notification.NotificationType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Lot C-36 — the P1 events of the delivery journey, turned into in-app notifications for the right
 * people. Each method is called once the action has succeeded; each is best-effort (never fails the
 * action) and idempotent (event key per recipient).
 *
 * <p>Recipients are user ids: the sender is the need's {@code userId}; the courier is the
 * {@code coreUserId} of their gofp profile; the relay is the {@code coreUserId} of the freelancer
 * whose {@code coreFreelancerId} the relay point carries.
 *
 * <p>Since the notification matrix (D-280) every message is a catalog text written once per language
 * ({@code notify.gofp.inbox.*}) sent through the automatic sending system: the person reads it in the language of their
 * account, the inbox keeps it, and an event that asks for action also reaches the live channel and the mobile push
 * (skipped while the person is using the app). {@code params} still travel as inbox metadata for the app.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InAppEvents {

    public static final String LINK_SHIPMENT = "SHIPMENT";
    public static final String LINK_COURSE = "COURSE";
    public static final String LINK_RELAY_PARCEL = "RELAY_PARCEL";

    /** Catalog keys (seed i18n-016). Variants without a name / a price exist so that no placeholder is left in a text. */
    static final String K = "notify.gofp.inbox.";
    static final String INFO = "INFO";
    static final String IMPORTANT = "IMPORTANT";

    private final InAppNotificationService inbox;
    private final IDeliveryNeedRepository needs;
    private final IAnnouncementRepository announcements;
    private final GofpFreelancerRepository freelancers;
    private final GofpRelayPointRepository relayPoints;
    private final GofpUserRepository users;
    private final AddressUseCase addresses;

    /** A courier applied to the sender's announcement. */
    public Mono<Void> candidateApplied(UUID announcementId, UUID responderId, BigDecimal price) {
        return safe(announcements.findById(announcementId)
                .flatMap(a -> Mono.justOrEmpty(a.getDeliveryNeedId()))
                .flatMap(needs::findById)
                .flatMap(need -> courier(responderId).flatMap(this::fullName).defaultIfEmpty("")
                        .flatMap(name -> {
                            String amount = xaf(price);
                            String key = K + "candidate." + (name.isBlank() ? "applied_anon" : "applied")
                                    + (amount != null ? "_price" : "");
                            return inbox.emitLocalized(need.getUserId(), NotificationType.CANDIDATE_APPLIED,
                                    "applied:" + announcementId + ":" + responderId, IMPORTANT, key,
                                    params("name", name, "price", amount, "ref", ref(need.getId())),
                                    LINK_SHIPMENT, need.getId());
                        })));
    }

    /** The sender invited (assigned directly) a courier, who has to accept. */
    public Mono<Void> courseOffered(NeedInvitation inv) {
        return safe(needs.findById(inv.getDeliveryNeedId())
                .flatMap(need -> Mono.zip(place(need.getPickupAddressId()), place(need.getDeliveryAddressId()),
                                freelancers.findById(inv.getFreelancerId()))
                        .flatMap(t -> {
                            String from = t.getT1();
                            String to = t.getT2();
                            String amount = inv.getEstimatedPrice() != null
                                    ? xaf(BigDecimal.valueOf(inv.getEstimatedPrice())) : null;
                            return inbox.emitLocalized(t.getT3().getCoreUserId(), NotificationType.COURSE_OFFERED,
                                    "offered:" + inv.getId(), IMPORTANT,
                                    K + (amount != null ? "course.offered_price" : "course.offered"),
                                    params("from", from, "to", to, "price", amount, "ref", ref(need.getId())),
                                    LINK_COURSE, need.getId());
                        })));
    }

    /** The courier is elected (invitation accepted, or candidate chosen by the sender). */
    public Mono<Void> courierAssigned(DeliveryNeed need, GofpFreelancer courier) {
        String key = "assigned:" + need.getId() + ":" + courier.getId();
        String ref = ref(need.getId());
        return safe(fullName(courier).defaultIfEmpty("").flatMap(name -> inbox.emitLocalized(need.getUserId(),
                        NotificationType.COURSE_ACCEPTED, key, IMPORTANT,
                        K + (name.isBlank() ? "course.accepted_anon" : "course.accepted"),
                        params("name", name, "ref", ref), LINK_SHIPMENT, need.getId()))
                .then(Mono.defer(() -> inbox.emitLocalized(courier.getCoreUserId(), NotificationType.COURIER_SELECTED,
                        key, IMPORTANT, K + "course.selected",
                        params("ref", ref), LINK_COURSE, need.getId()))));
    }

    /** An invitation was declined, or expired unanswered: the sender has to choose someone else. */
    public Mono<Void> invitationClosed(NeedInvitation inv) {
        boolean declined = NeedInvitation.DECLINED.equals(inv.getStatus());
        boolean expired = NeedInvitation.EXPIRED.equals(inv.getStatus());
        if (!declined && !expired) {
            return Mono.empty();
        }
        return safe(needs.findById(inv.getDeliveryNeedId())
                .flatMap(need -> courier(inv.getFreelancerId()).flatMap(this::fullName).defaultIfEmpty("")
                        .flatMap(name -> inbox.emitLocalized(need.getUserId(),
                                declined ? NotificationType.INVITATION_DECLINED : NotificationType.INVITATION_EXPIRED,
                                "invitation-closed:" + inv.getId(), IMPORTANT,
                                K + (!declined ? "invitation.expired" : name.isBlank() ? "invitation.declined_anon"
                                        : "invitation.declined"),
                                params("name", name, "ref", ref(need.getId())), LINK_SHIPMENT, need.getId()))));
    }

    /** The sender chose this relay point for the parcel. */
    public Mono<Void> relayChosen(DeliveryNeed need) {
        if (need.getTargetRelayPointId() == null) {
            return Mono.empty();
        }
        return safe(relay(need.getTargetRelayPointId())
                .flatMap(rp -> relayOwner(rp).flatMap(owner -> inbox.emitLocalized(owner,
                        NotificationType.RELAY_PARCEL_INCOMING, "relay-chosen:" + need.getId() + ":" + rp.getId(),
                        IMPORTANT, K + "relay.incoming",
                        params("ref", ref(need.getId())), LINK_RELAY_PARCEL, need.getId()))));
    }

    /** The courier picked the parcel up (pickup code checked). */
    public Mono<Void> pickedUp(UUID needId) {
        return safe(needs.findById(needId).flatMap(need -> inbox.emitLocalized(need.getUserId(),
                NotificationType.PARCEL_PICKED_UP, "picked-up:" + needId, INFO, K + "parcel.picked_up",
                params("ref", ref(needId)), LINK_SHIPMENT, needId)));
    }

    /** The parcel was deposited at the relay point: sender and relay are told. */
    public Mono<Void> depositedAtRelay(UUID needId, UUID relayPointOrHubId) {
        return safe(needs.findById(needId).flatMap(need -> relay(relayPointOrHubId).flatMap(rp -> {
            String relayName = rp.getName() != null && !rp.getName().isBlank() ? rp.getName() : "";
            Mono<Void> toSender = inbox.emitLocalized(need.getUserId(), NotificationType.PARCEL_AT_RELAY,
                    "at-relay:" + needId, INFO, K + (relayName.isBlank() ? "parcel.at_relay_anon" : "parcel.at_relay"),
                    params("relay", relayName, "ref", ref(needId)), LINK_SHIPMENT, needId);
            Mono<Void> toRelay = relayOwner(rp).flatMap(owner -> inbox.emitLocalized(owner,
                    NotificationType.RELAY_PARCEL_RECEIVED, "at-relay:" + needId, IMPORTANT, K + "relay.parcel_received",
                    params("ref", ref(needId)), LINK_RELAY_PARCEL, needId));
            return toSender.then(toRelay);
        })));
    }

    /**
     * The parcel reached its recipient: sender and courier are told, and the relay when it was
     * collected there ({@code relayPointOrHubId} non null).
     */
    public Mono<Void> handedOver(UUID needId, UUID courierFreelancerId, UUID relayPointOrHubId) {
        return safe(needs.findById(needId).flatMap(need -> {
            String key = "handed-over:" + needId;
            String text = K + "parcel.handed_over";
            Mono<Void> toSender = inbox.emitLocalized(need.getUserId(), NotificationType.PARCEL_HANDED_OVER, key, INFO,
                    text, params("ref", ref(needId)), LINK_SHIPMENT, needId);
            Mono<Void> toCourier = courier(courierFreelancerId).flatMap(c -> inbox.emitLocalized(c.getCoreUserId(),
                    NotificationType.PARCEL_HANDED_OVER, key, INFO, text,
                    params("ref", ref(needId)), LINK_COURSE, needId));
            Mono<Void> toRelay = relayPointOrHubId == null ? Mono.empty()
                    : relay(relayPointOrHubId).flatMap(this::relayOwner).flatMap(owner -> inbox.emitLocalized(owner,
                            NotificationType.PARCEL_HANDED_OVER, key, INFO, text,
                            params("ref", ref(needId)), LINK_RELAY_PARCEL, needId));
            return toSender.then(toCourier).then(toRelay);
        }));
    }

    /**
     * Lot C-59 — a deposit used up the relay point's last free place. The relay owner is told (once
     * per deposit that filled it), and so is every sender whose parcel targets this relay point and
     * is not deposited yet (once per shipment). The relay's notification links to the parcel that
     * filled it, so the app files it in the relay space.
     */
    public Mono<Void> relayFull(GofpRelayPoint rp, Flux<DeliveryNeed> waiting, UUID fillingDepositId,
                                UUID fillingNeedId) {
        String relayName = rp.getName() != null && !rp.getName().isBlank() ? rp.getName().strip() : "";
        Integer applied = RelayPointDirectoryService.effectiveCapacity(rp);
        String capacity = applied != null ? String.valueOf(applied) : null;
        Mono<Void> toRelay = relayOwner(rp).flatMap(owner -> inbox.emitLocalized(owner, NotificationType.RELAY_FULL,
                "relay-full:" + rp.getId() + ":" + fillingDepositId, IMPORTANT,
                K + (capacity != null ? "relay.full_capacity" : "relay.full"),
                params("capacity", capacity, "relay", relayName),
                fillingNeedId != null ? LINK_RELAY_PARCEL : null, fillingNeedId));
        Mono<Void> toSenders = waiting
                .filter(need -> need.getUserId() != null)
                .concatMap(need -> inbox.emitLocalized(need.getUserId(), NotificationType.CHOSEN_RELAY_FULL,
                        "relay-full:" + need.getId(), IMPORTANT,
                        K + (relayName.isBlank() ? "relay.chosen_full_anon" : "relay.chosen_full"),
                        params("relay", relayName, "ref", ref(need.getId())), LINK_SHIPMENT, need.getId()))
                .then();
        return safe(toRelay.then(toSenders));
    }

    // ── helpers ──────────────────────────────────────────────────────────

    /** Short public reference of a delivery need (first 8 characters of its id, upper case). */
    static String ref(UUID needId) {
        return needId == null ? "" : needId.toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }

    static String xaf(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) return null;
        return amount.setScale(0, RoundingMode.HALF_UP).toPlainString();
    }

    private Mono<GofpFreelancer> courier(UUID freelancerOrCoreId) {
        if (freelancerOrCoreId == null) return Mono.empty();
        return freelancers.findById(freelancerOrCoreId)
                .switchIfEmpty(Mono.defer(() -> freelancers.findByCoreFreelancerId(freelancerOrCoreId)));
    }

    private Mono<GofpRelayPoint> relay(UUID relayPointOrHubId) {
        return relayPoints.findById(relayPointOrHubId)
                .switchIfEmpty(Mono.defer(() -> relayPoints.findByCoreRelayPointId(relayPointOrHubId)));
    }

    private Mono<UUID> relayOwner(GofpRelayPoint rp) {
        if (rp.getCoreFreelancerId() == null) return Mono.empty();
        return freelancers.findByCoreFreelancerId(rp.getCoreFreelancerId())
                .flatMap(f -> Mono.justOrEmpty(f.getCoreUserId()));
    }

    /** Commercial name when the profile has one (no lookup). */
    private static String nameOf(GofpFreelancer f) {
        return f.getCommercialName() != null ? f.getCommercialName().strip() : "";
    }

    private Mono<String> fullName(GofpFreelancer f) {
        if (f.getCoreUserId() == null) return Mono.justOrEmpty(blankToNull(nameOf(f)));
        return users.findByCoreUserId(f.getCoreUserId())
                .flatMap(u -> Mono.justOrEmpty(NeedAnnouncementService.fullName(u.getFirstName(), u.getLastName())))
                .switchIfEmpty(Mono.defer(() -> Mono.justOrEmpty(blankToNull(nameOf(f)))));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    /** « Quartier, Ville » of an address, or its city, or « ? ». */
    private Mono<String> place(UUID addressId) {
        if (addressId == null) return Mono.just("?");
        return addresses.getAddressById(addressId)
                .map(dto -> {
                    var a = dto.getAddress();
                    if (a == null) return "?";
                    String q = a.getQuarter().orElse(null);
                    String c = a.getCity();
                    String label = q != null && !q.isBlank() ? q + (c != null && !c.isBlank() ? ", " + c : "")
                            : (c != null && !c.isBlank() ? c : null);
                    return label != null ? label : "?";
                })
                .onErrorReturn("?")
                .defaultIfEmpty("?");
    }

    private static Mono<Void> safe(Mono<Void> work) {
        return work.onErrorResume(e -> {
            log.warn("In-app event not notified: {}", e.getMessage());
            return Mono.empty();
        });
    }
}
