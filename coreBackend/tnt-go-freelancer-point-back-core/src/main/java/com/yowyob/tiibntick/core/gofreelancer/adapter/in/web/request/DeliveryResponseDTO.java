package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request;

import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryUrgency;
import java.time.Instant;
import java.util.UUID;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.RelayPointPublicView;
import lombok.Data;

/**
 * DTO representing the response for a delivery.
 *
 * @author François-Charles ATANGA
 * @date 07/07/2026
 */
@Data
public class DeliveryResponseDTO {
    private UUID id;
    private UUID announcementId;
    private UUID deliveryNeedId;
    private UUID freelancerId;
    private DeliveryStatus status;
    /** The parcel's tracking code (TNT-AAAAMMJJ-XXXXXXXX), the one the public tracking page takes. */
    private String trackingCode;
    @JsonDeserialize(using = DeliveryUrgencyInputDeserializer.class)
    private DeliveryUrgency urgency;
    private Double tarif;
    private Double noteLivreur;
    private Instant pickupMinTime;
    private Instant pickupMaxTime;
    private Instant deliveryMinTime;
    private Instant deliveryMaxTime;
    private Instant estimatedDelivery;
    private Integer duration;
    private Double deliveryNote;
    private Double distanceKm;

    // Enriched fields from related entities
    private String announcementTitle;
    private String freelancerFirstName;
    private String freelancerLastName;
    private String freelancerPhone;

    /** Relay point chosen by the sender for this delivery ({@code null}: delivered to the recipient). */
    private UUID targetRelayPointId;
    /** Public view of that relay point (name, address, position — no data about its owner). */
    private RelayPointPublicView targetRelayPoint;
}
