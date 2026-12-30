package com.yowyob.tiibntick.core.linkback.adapter.in.web.response;

import com.yowyob.tiibntick.core.linkback.domain.model.PoolingSuggestion;

import java.time.Instant;
import java.util.UUID;

/**
 * A pooling suggestion. {@code myRole} is GIVER (leaves the parcel at the relay point) or TAKER (takes it on from
 * there), null for a relay-point listing. The positions of the two couriers are never part of it.
 */
public record PoolingSuggestionResponse(UUID id, UUID deliveryId, UUID giverId, UUID takerId, String myRole, UUID hubId,
                                        String hubName, double hubLatitude, double hubLongitude, double giverToHubKm,
                                        double hubToDestinationKm, double giverSavedKm, double takerDetourKm,
                                        double netSavedKm, boolean roadChecked, String status, Boolean giverAccepted, Boolean takerAccepted,
                                        UUID responsibleId, Instant expiresAt, Instant depositedAt, Instant completedAt,
                                        Instant createdAt) {

    public static PoolingSuggestionResponse of(PoolingSuggestion s, UUID viewer) {
        String role = viewer == null ? null : viewer.equals(s.getGiverId()) ? "GIVER" : viewer.equals(s.getTakerId()) ? "TAKER" : null;
        return new PoolingSuggestionResponse(s.getId(), s.getDeliveryId(), s.getGiverId(), s.getTakerId(), role, s.getHubId(),
                s.getHubName(), s.getHubPoint().latitude(), s.getHubPoint().longitude(), s.getGiverToHubKm(),
                s.getHubToDestinationKm(), s.getGiverSavedKm(), s.getTakerDetourKm(), s.getNetSavedKm(), s.isRoadChecked(),
                s.getStatus().name(), s.getGiverAccepted(), s.getTakerAccepted(), s.getResponsibleId(), s.getExpiresAt(),
                s.getDepositedAt(), s.getCompletedAt(), s.getCreatedAt());
    }
}
