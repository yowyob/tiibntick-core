package com.yowyob.tiibntick.core.linkback.domain.model;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.domain.exception.LinkAccessDeniedException;
import com.yowyob.tiibntick.core.linkback.domain.exception.PoolingException;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

/**
 * A suggestion that courier A (the giver) leaves a parcel at a relay point and courier B (the taker) takes it on from
 * there. Nobody imposes it: it exists only if both accept. The giver stays responsible for the parcel until the taker
 * confirms having received it.
 */
@Getter
@Builder(toBuilder = true)
public class PoolingSuggestion {

    private final UUID id;
    private final UUID tenantId;
    /** The delivery of the parcel that changes hands. */
    private final UUID deliveryId;
    private final UUID giverId;
    private final UUID takerId;
    /** The taker's own delivery, whose route makes the transfer worthwhile. */
    private final UUID takerDeliveryId;
    private final UUID hubId;
    private final String hubName;
    private final GeoPoint hubPoint;
    private final double giverToHubKm;
    private final double hubToDestinationKm;
    private final double giverSavedKm;
    private final double takerDetourKm;
    private final double netSavedKm;
    /** True when the kilometres come from the road (routing service), false when they are straight-line estimates. */
    private final boolean roadChecked;
    private PoolingStatus status;
    private Boolean giverAccepted;
    private Boolean takerAccepted;
    private UUID responsibleId;
    private final Instant expiresAt;
    private Instant depositedAt;
    private Instant completedAt;
    private final Instant createdAt;
    private Instant updatedAt;

    public static PoolingSuggestion suggest(UUID tenantId, UUID deliveryId, UUID giverId, UUID takerId, UUID takerDeliveryId,
                                            UUID hubId, String hubName, GeoPoint hubPoint, PoolingPlanner.Plan plan,
                                            PoolingPolicy policy, Instant now) {
        return suggest(tenantId, deliveryId, giverId, takerId, takerDeliveryId, hubId, hubName, hubPoint, plan, policy, now, false);
    }

    public static PoolingSuggestion suggest(UUID tenantId, UUID deliveryId, UUID giverId, UUID takerId, UUID takerDeliveryId,
                                            UUID hubId, String hubName, GeoPoint hubPoint, PoolingPlanner.Plan plan,
                                            PoolingPolicy policy, Instant now, boolean roadChecked) {
        if (giverId.equals(takerId)) {
            throw new PoolingException("A courier cannot hand a parcel over to themselves");
        }
        return PoolingSuggestion.builder()
                .id(UUID.randomUUID()).tenantId(tenantId).deliveryId(deliveryId).giverId(giverId).takerId(takerId)
                .takerDeliveryId(takerDeliveryId).hubId(hubId).hubName(hubName).hubPoint(hubPoint)
                .giverToHubKm(plan.giverToHubKm()).hubToDestinationKm(plan.hubToDestinationKm())
                .roadChecked(roadChecked).giverSavedKm(plan.giverSavedKm()).takerDetourKm(plan.takerDetourKm()).netSavedKm(plan.netSavedKm())
                .status(PoolingStatus.SUGGESTED).responsibleId(giverId)
                .expiresAt(now.plus(policy.validity())).createdAt(now).updatedAt(now).build();
    }

    public boolean involves(UUID actorId) {
        return giverId.equals(actorId) || takerId.equals(actorId);
    }

    public boolean isExpiredAt(Instant now) {
        return status == PoolingStatus.SUGGESTED && !now.isBefore(expiresAt);
    }

    /** One party's answer. A refusal ends it at once; the second acceptance makes it a go. */
    public void answerBy(UUID actorId, boolean accept, Instant now) {
        assertParty(actorId);
        if (status != PoolingStatus.SUGGESTED) {
            throw new PoolingException("This suggestion is no longer waiting for answers (" + status + ")");
        }
        if (isExpiredAt(now)) {
            throw new PoolingException("This suggestion has expired");
        }
        if (giverId.equals(actorId)) {
            giverAccepted = accept;
        } else {
            takerAccepted = accept;
        }
        if (!accept) {
            status = PoolingStatus.DECLINED;
        } else if (Boolean.TRUE.equals(giverAccepted) && Boolean.TRUE.equals(takerAccepted)) {
            status = PoolingStatus.ACCEPTED;
        }
        updatedAt = now;
    }

    /** The giver left the parcel at the relay point (already checked against the delivery itself). */
    public void markDeposited(UUID actorId, Instant now) {
        if (!giverId.equals(actorId)) {
            throw new LinkAccessDeniedException("Only the courier who gives the parcel confirms the deposit");
        }
        if (status != PoolingStatus.ACCEPTED) {
            throw new PoolingException("The deposit is confirmed once both couriers accepted (" + status + ")");
        }
        status = PoolingStatus.DEPOSITED;
        depositedAt = now;
        updatedAt = now;
    }

    /** The taker confirms having received the parcel: the responsibility moves to them. */
    public void complete(UUID actorId, Instant now) {
        if (!takerId.equals(actorId)) {
            throw new LinkAccessDeniedException("Only the courier who takes the parcel confirms its reception");
        }
        if (status != PoolingStatus.DEPOSITED) {
            throw new PoolingException("The parcel is not waiting at the relay point (" + status + ")");
        }
        status = PoolingStatus.COMPLETED;
        responsibleId = takerId;
        completedAt = now;
        updatedAt = now;
    }

    /** Either courier may withdraw until the parcel has been left at the relay point. */
    public void cancelBy(UUID actorId, Instant now) {
        assertParty(actorId);
        if (status != PoolingStatus.SUGGESTED && status != PoolingStatus.ACCEPTED) {
            throw new PoolingException("It is too late to cancel: " + status);
        }
        status = PoolingStatus.CANCELLED;
        updatedAt = now;
    }

    public void expire(Instant now) {
        if (isExpiredAt(now)) {
            status = PoolingStatus.EXPIRED;
            updatedAt = now;
        }
    }

    private void assertParty(UUID actorId) {
        if (!involves(actorId)) {
            throw new LinkAccessDeniedException("This suggestion does not concern you");
        }
    }
}
