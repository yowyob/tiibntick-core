package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AddressDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.PacketDTO;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.AnnouncementStatus;
import java.time.Instant;
import java.util.UUID;
import lombok.Data;

/**
 * DTO representing the response for an announcement.
 *
 * @author François-Charles ATANGA
 * @date 03/02/2026
 *       Note: Added explicit setters for complex objects (pickupAddress,
 *       deliveryAddress, packet)
 *       to resolve mapping issues where Lombok setters were not being detected
 *       correctly.
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AnnouncementResponseDTO {
    private UUID id;
    private UUID clientId;
    private String title;
    private String description;
    private AnnouncementStatus status;
    private Instant createdAt;
    private Instant updatedAt;
    private String recipientFirstName;
    private String recipientLastName;
    private String recipientEmail;
    private String recipientPhone;
    private String shipperFirstName;
    private String shipperLastName;
    private String shipperEmail;
    private String shipperPhone;
    private Double amount;
    private String currency;
    private String pricingMode;
    private String signatureUrl;
    private String paymentMethod;
    private String transportMethod;
    private Double distance;
    private Integer duration;
    private UUID destinationRelayPointId;
    private Double logisticsPrice;

    /**
     * Type de véhicule requis par le client (optionnel).
     * Null si le client accepte tous les types.
     */
    private String requiredVehicleType;

    private AddressDTO pickupAddress;
    private AddressDTO deliveryAddress;
    private PacketDTO packet;

    // Assigned delivery person info (populated when status is ASSIGNED)
    private UUID assignedFreelancerId;
    private String assignedFreelancerFirstName;
    private String assignedFreelancerLastName;
    private String assignedFreelancerEmail;
    private String assignedFreelancerPhone;

    /** Delivery created in delivery-core after assign (same id mirrored locally when possible). */
    private UUID deliveryId;
    /** Public tracking code from delivery-core, when available. */
    private String trackingCode;
    /**
     * Plain pickup OTP returned once at assign time (shipper confirmation).
     * Null on subsequent GETs — only the BCrypt hash is persisted.
     */
    private String confirmationCode;

    /**
     * Plain delivery OTP, present ONLY when {@code tnt.gofp.delivery-otp.preview-mode=true}.
     * Never set in production. Distinct name from {@code confirmationCode} so no existing
     * BFF or client mapping accidentally relays it.
     */
    private String deliveryConfirmationCode;

    /**
     * {@code "PREVIEW_ONLY"} when {@code deliveryConfirmationCode} is set; absent otherwise.
     * Mirrors the kernel's delivery-mode convention for OTP exposure.
     */
    private String deliveryOtpDeliveryMode;

    /**
     * D-407: the viewing courier's own answer to this announcement (price, state, date), only in the list of the
     * announcements a courier answered. {@code status}: SENT (waiting for the client), ACCEPTED, REJECTED or CANCELLED.
     */
    private MyResponse myResponse;

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class MyResponse {
        private UUID id;
        private java.math.BigDecimal proposedPrice;
        private String currency;
        private String status;
        private Instant respondedAt;
    }

    public void setPickupAddress(AddressDTO pickupAddress) {
        this.pickupAddress = pickupAddress;
    }

    public void setDeliveryAddress(AddressDTO deliveryAddress) {
        this.deliveryAddress = deliveryAddress;
    }

    public void setPacket(PacketDTO packet) {
        this.packet = packet;
    }
}
