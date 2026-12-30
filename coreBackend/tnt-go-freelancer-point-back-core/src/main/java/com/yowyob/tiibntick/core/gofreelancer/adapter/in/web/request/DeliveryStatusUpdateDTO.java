package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.jackson.DeliveryStatusInputDeserializer;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

/**
 * DTO for updating delivery status (state transitions).
 *
 * <p>When {@code status == DELIVERED} and {@code relayPointId} is provided,
 * a {@link com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayDeposit}
 * is automatically created to track the parcel's custody at the relay point.</p>
 *
 * @author François-Charles ATANGA
 */
@Data
public class DeliveryStatusUpdateDTO {

    /** D-192 — {@code AT_RELAY_POINT} (former name) is read as {@code AT_RELAY_HUB}. */
    @NotNull
    @JsonDeserialize(using = DeliveryStatusInputDeserializer.class)
    private DeliveryStatus status;

    /**
     * 6-digit confirmation code required for status transitions that need physical proof:
     * <ul>
     *   <li>{@code PICKED_UP} — code given by the shipper to confirm parcel handoff</li>
     *   <li>{@code DELIVERED} (direct, no relay point) — code given by the recipient to confirm receipt</li>
     * </ul>
     * Not required for {@code IN_TRANSIT}, {@code FAILED}, {@code CANCELLED}, or relay-point delivery.
     */
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String confirmationCode;

    // ── Point-relais deposit fields (only required when status == DELIVERED via relay) ──

    /**
     * UUID of the relay point where the parcel is deposited.
     * When non-null and status == DELIVERED, triggers automatic RelayDeposit creation.
     */
    private UUID relayPointId;

    /**
     * Ignored. Kept so that existing clients sending it are not rejected: the client who will pick
     * up the parcel is always the owner of the delivery need, never a value from the request.
     */
    private UUID clientId;

    /**
     * Storage fee charged by the relay point per day (or per period).
     * Defaults to 0.0 if not provided.
     */
    private Double storageFee = 0.0;
    /** Why the delivery failed or is cancelled (FAILED / CANCELLED only). */
    @Size(max = TntInputLimits.LONG_TEXT)
    private String reason;

    /**
     * D-371 — position of the courier at the hand-over ({@code DELIVERED} only): kept with the proof of delivery.
     * Optional; a position needs both values.
     */
    private Double latitude;
    private Double longitude;
}
