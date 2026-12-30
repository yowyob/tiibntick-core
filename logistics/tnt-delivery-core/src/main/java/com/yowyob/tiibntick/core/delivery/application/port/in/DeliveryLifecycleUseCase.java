package com.yowyob.tiibntick.core.delivery.application.port.in;

import com.yowyob.tiibntick.core.delivery.application.port.in.command.*;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Delivery;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.EtaEstimate;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Inbound port governing the complete delivery lifecycle state machine.
 *
 * <p> — Added FreelancerOrg integration methods.
 *
 * @author MANFOUO Braun
 */
public interface DeliveryLifecycleUseCase {

    /** Confirms parcel pickup. Transitions: CREATED → PICKED_UP */
    Mono<Delivery> confirmPickup(ConfirmPickupCommand command);

    /** Starts transit. Transitions: PICKED_UP → IN_TRANSIT */
    Mono<Delivery> startTransit(StartTransitCommand command);

    /** Deposits at relay point. Transitions: IN_TRANSIT → AT_RELAY_POINT */
    Mono<Delivery> depositAtRelayHub(DepositAtRelayHubCommand command);

    /** Resumes from relay point. Transitions: AT_RELAY_POINT → IN_TRANSIT */
    Mono<Delivery> resumeFromRelayHub(ResumeFromRelayHubCommand command);

    /** Row D8: last leg towards the recipient. */
    Mono<Delivery> startFinalLeg(StartFinalLegCommand command);

    /** Row D6 with another courier: the parcel waiting at a relay hub is taken on by a different courier (pooling). */
    Mono<Delivery> handOverFromRelayHub(com.yowyob.tiibntick.core.delivery.application.port.in.command.HandOverFromRelayHubCommand command);

    /** Updates real-time GPS and refines ETA. No status change. */
    Mono<EtaEstimate> updateLocation(UpdateDeliveryLocationCommand command);

    /** Completes the delivery. Transitions: IN_TRANSIT → DELIVERED */
    Mono<Delivery> completeDelivery(CompleteDeliveryCommand command);

    /** Marks delivery as failed. Transitions: IN_TRANSIT | PICKED_UP → FAILED */
    Mono<Delivery> recordFailedAttempt(RecordFailedAttemptCommand command);

    /** Cancels the delivery. Transitions: CREATED | PICKED_UP → CANCELLED */
    Mono<Delivery> cancelDelivery(CancelDeliveryCommand command);

    /**
     * Cancels a delivery of ANY tenant on behalf of a platform administrator (TNT_ADMIN): support and clean-up of
     * a delivery its owner can no longer cancel. The reason is mandatory. Same state rules as
     * {@link #cancelDelivery}; the administrator and the delivery's tenant are written to the audit log.
     */
    Mono<Delivery> cancelDeliveryAsPlatformAdmin(java.util.UUID deliveryId, java.util.UUID adminUserId, String reason);

    /**
     * Records the terms agreed for the mission (price, pickup and hand-over windows). No status
     * change. Called once the sender has selected a response, by the caller that owns the product
     * rules for those terms.
     */
    Mono<Delivery> recordAgreedTerms(RecordAgreedTermsCommand command);

    /** Moves the delivery address of a delivery still on its way (D-342); no status change, one {@code DeliveryRedirected}. */
    Mono<Delivery> redirect(com.yowyob.tiibntick.core.delivery.application.port.in.command.RedirectDeliveryCommand command);

    // ── : FreelancerOrg integration ────────────────────────────────────

    /**
     * Assigns a FreelancerOrganization as the executor of this delivery.
     *
     * <p>Called when a client selects a FreelancerOrg's announcement response.
     * Sets platform="FREELANCER", records the org UUID and role.
     *
     * @param command the assignment command
     * @return updated Delivery with FreelancerOrg context
     */
    Mono<Delivery> assignToFreelancerOrg(AssignFreelancerOrgCommand command);

    /**
     * Records the FreelancerVehicle and equipment selected for this mission.
     *
     * <p>Called upon receiving the {@code tnt.vehicle.assigned_to_mission} Kafka event
     * from tnt-resource-core, confirming which vehicle was assigned.
     *
     * @param deliveryId   the delivery UUID
     * @param vehicleId    the FreelancerVehicle UUID
     * @param equipmentIds the deployed FreelancerEquipment IDs
     * @return updated Delivery
     */
    Mono<Delivery> recordFreelancerVehicleAssigned(java.util.UUID deliveryId,
            String vehicleId, List<String> equipmentIds);
}
