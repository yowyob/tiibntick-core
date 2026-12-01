package com.yowyob.tiibntick.core.gofreelancer.application.usecase;

import com.yowyob.tiibntick.core.gofreelancer.application.service.FreelancerVehicleApplicationService;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.FreelancerVehicle;

/**
 * D-191 — the free trunk volume of a courier, shared by the matching ({@link MatchingUseCase}) and the re-ranking of
 * the candidates ({@code SubscriptionConfirmationConsumer}) so that both follow one rule.
 *
 * <p>A trunk is <strong>unknown</strong> when its length, width or height is missing or ≤ 0 (a courier registered by
 * the app gives only a load in kg): the free volume is then {@code null}, and the volume filter does not apply to that
 * courier — he stays a candidate, ranked after the couriers whose trunk fits (TOPSIS criterion C3 counts
 * {@code null} as 0). A <strong>known</strong> trunk gives {@code max(0, trunk − volume already carried)}, and the
 * filter still applies to it. No default volume per vehicle type is invented.</p>
 */
public final class TrunkVolumes {

    private TrunkVolumes() {
    }

    /** True when the three trunk dimensions are given and positive. */
    public static boolean isKnown(FreelancerVehicle vehicle) {
        return vehicle != null
                && positive(vehicle.getTrunkLength())
                && positive(vehicle.getTrunkWidth())
                && positive(vehicle.getTrunkHeight());
    }

    /**
     * The free trunk volume in m³, or {@code null} when the trunk is unknown.
     *
     * @param occupiedM3 volume of the parcels the courier already carries
     */
    public static Double availableM3(FreelancerVehicle vehicle, double occupiedM3,
                                     FreelancerVehicleApplicationService volumes) {
        if (!isKnown(vehicle)) {
            return null;
        }
        double trunkTotal = volumes.calculateVolumeInM3(vehicle.getTrunkLength(), vehicle.getTrunkWidth(),
                vehicle.getTrunkHeight(), vehicle.getTrunkDimensionUnit());
        return Math.max(0.0, trunkTotal - occupiedM3);
    }

    /** The volume filter: an unknown trunk ({@code null}) is never filtered; a known one must hold the parcel. */
    public static boolean fits(Double availableM3, double packetVolumeM3) {
        return packetVolumeM3 <= 0 || availableM3 == null || availableM3 >= packetVolumeM3;
    }

    private static boolean positive(Double value) {
        return value != null && value > 0;
    }
}
