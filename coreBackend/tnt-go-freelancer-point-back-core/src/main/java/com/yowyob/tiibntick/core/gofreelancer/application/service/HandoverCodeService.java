package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.HandoverCodesDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

/**
 * Lot C-53 — the owner of a delivery need reads the two handover codes of its delivery: the pickup
 * code (given to the courier when he takes the parcel) and the delivery code (passed on to the
 * recipient). Nobody else may read them, the elected courier included.
 *
 * <p>Order of checks: unknown need → 404; caller is not the owner → 403; no courier elected yet
 * (no delivery for the need) → 409 {@value #NO_COURIER_YET}. Strict ownership: unlike the other
 * need routes, this one does not follow {@code tnt.gofp.ownership-guard.enabled}.
 */
@Service
@RequiredArgsConstructor
public class HandoverCodeService {

    public static final String NO_COURIER_YET = "NO_COURIER_YET";

    /** Statuses in which the parcel has not been picked up yet: the pickup code is still needed. */
    private static final Set<DeliveryStatus> BEFORE_PICKUP = EnumSet.of(
            DeliveryStatus.CREATED, DeliveryStatus.ASSIGNED, DeliveryStatus.PAUSED_BY_INCIDENT,
            DeliveryStatus.INCIDENT_REPORTED);

    /** Statuses after which no code is needed any more. */
    private static final Set<DeliveryStatus> FINISHED = EnumSet.of(
            DeliveryStatus.DELIVERED, DeliveryStatus.CANCELLED, DeliveryStatus.FAILED);

    private final IDeliveryNeedRepository needs;
    private final DeliveryRepository deliveries;
    private final DeliveryOtpService otp;

    public Mono<HandoverCodesDTO> forOwner(UUID needId, UUID callerId) {
        return needs.findById(needId)
                .switchIfEmpty(Mono.error(new IllegalArgumentException("DeliveryNeed not found: " + needId)))
                .flatMap(need -> callerId != null && callerId.equals(need.getUserId())
                        ? Mono.just(need)
                        : Mono.error(new AccessDeniedException("This delivery need belongs to another user")))
                .flatMap(need -> deliveries.findByDeliveryNeedId(need.getId())
                        .filter(d -> d.getFreelancerId() != null)
                        .switchIfEmpty(Mono.error(new CodedStatusException(HttpStatus.CONFLICT, NO_COURIER_YET,
                                "No courier has been elected for this delivery need yet")))
                        .flatMap(delivery -> recipientHoldsDeliveryCode(need)
                                .flatMap(recipientHolds -> codesOf(delivery, need.mode().name(), recipientHolds))));
    }

    /**
     * The recipient alone holds the delivery code (D-312 B, D-314 Q2): a chosen account, a person reached by
     * e-mail or phone (the code is in the message sent to them), or an older need whose typed contact turns out to
     * be an account. Never when the sender keeps everything (SELF, SURPRISE_*, NO_CONTACT).
     */
    Mono<Boolean> recipientHoldsDeliveryCode(com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed need) {
        com.yowyob.tiibntick.core.gofreelancer.domain.model.RecipientMode mode = need.mode();
        if (need.getRecipientMode() != null) {
            return Mono.just(!mode.senderHoldsDeliveryCode());
        }
        // an older need: hidden only when its recipient has an account (the owner keeps what he always had otherwise)
        return parties == null ? Mono.just(false) : parties.recipientAccountOf(need).hasElement();
    }

    private ParcelParties parties;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setParties(ParcelParties parties) {
        this.parties = parties;
    }

    /** The pickup code is still needed: the parcel has not been picked up yet. */
    public static boolean pickupStillOpen(Delivery delivery) {
        DeliveryStatus status = delivery.getStatus() != null ? delivery.getStatus() : DeliveryStatus.CREATED;
        return BEFORE_PICKUP.contains(status) && delivery.getActualPickupTime() == null;
    }

    /** The delivery code is still needed: the delivery is neither delivered, cancelled nor failed. */
    public static boolean deliveryStillOpen(Delivery delivery) {
        DeliveryStatus status = delivery.getStatus() != null ? delivery.getStatus() : DeliveryStatus.CREATED;
        return !FINISHED.contains(status);
    }

    private Mono<HandoverCodesDTO> codesOf(Delivery delivery, String mode, boolean recipientHolds) {
        DeliveryStatus status = delivery.getStatus() != null ? delivery.getStatus() : DeliveryStatus.CREATED;
        String holder = recipientHolds ? HandoverCodesDTO.RECIPIENT : HandoverCodesDTO.OWNER;
        boolean pickupUseful = pickupStillOpen(delivery);
        boolean deliveryUseful = deliveryStillOpen(delivery);
        if (!pickupUseful && !deliveryUseful) {
            return Mono.just(new HandoverCodesDTO(null, null, status.name(), holder, mode));
        }
        // the delivery code is not even read from the store when the owner may not see it
        return otp.readHandoverCodes(delivery, pickupUseful, deliveryUseful && !recipientHolds)
                .map(c -> new HandoverCodesDTO(c.pickupCode(), recipientHolds ? null : c.deliveryCode(), status.name(),
                        holder, mode));
    }
}
