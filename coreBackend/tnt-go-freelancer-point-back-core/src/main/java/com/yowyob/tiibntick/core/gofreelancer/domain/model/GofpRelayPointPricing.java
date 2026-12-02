package com.yowyob.tiibntick.core.gofreelancer.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Pricing policy for a Point Relais (storage/handling fees), FK'd to
 * {@link GofpRelayPoint#getId()} — distinct from the pre-existing
 * {@code RelayPointPricingPolicy}/{@code logistics_pricing}, whose FK actually
 * points at the vehicle {@code logistics} table (a naming collision, not a
 * usable relay-point pricing store).
 *
 * @author MANFOUO BRAUN
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("relay_point_pricing")
public class GofpRelayPointPricing {

    @Id
    @Column("id")
    private UUID id;

    @Column("relay_point_id")
    private UUID relayPointId;

    @Column("price_per_kg")
    private Double pricePerKg;

    @Column("price_per_cbm")
    private Double pricePerCbm;

    @Column("price_per_day")
    private Double pricePerDay;

    @Column("grace_period_days")
    private Integer gracePeriodDays;

    @Column("penalty_per_day")
    private Double penaltyPerDay;

    @Column("fragile_surcharge")
    private Double fragileSurcharge;

    @Column("perishable_surcharge")
    private Double perishableSurcharge;

    @Column("base_fee")
    private Double baseFee;

    @Column("currency")
    private String currency;

    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;
}
