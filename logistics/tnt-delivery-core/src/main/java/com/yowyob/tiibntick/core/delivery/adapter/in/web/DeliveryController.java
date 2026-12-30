package com.yowyob.tiibntick.core.delivery.adapter.in.web;

import com.yowyob.tiibntick.core.delivery.adapter.in.web.response.PublicTrackingResponse;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import com.yowyob.tiibntick.core.delivery.application.tracking.PublicTrackingRateLimiter;
import com.yowyob.tiibntick.core.delivery.domain.exception.DeliveryNotFoundException;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryFailureReason;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.delivery.adapter.in.web.request.CreateDirectDeliveryRequest;
import com.yowyob.tiibntick.core.delivery.adapter.in.web.request.UpdateLocationRequest;
import com.yowyob.tiibntick.core.delivery.adapter.in.web.response.DeliveryDetailResponse;
import com.yowyob.tiibntick.core.delivery.adapter.in.web.response.DeliveryResponseMapper;
import com.yowyob.tiibntick.core.delivery.adapter.in.web.response.EtaResponse;
import com.yowyob.tiibntick.core.delivery.application.port.in.CreateDirectDeliveryUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryLifecycleUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryQueryUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.*;
import com.yowyob.tiibntick.core.delivery.application.service.CoreDeliveryProofService;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.FreelancerRole;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * REST controller for delivery lifecycle management.
 *
 * <p> — Migrated from {@code @RequestHeader("X-Delivery-Person-Id")} to
 * {@code @CurrentUser TntUserIdentity} (tnt-auth-core).
 * The delivery person ID is resolved from the JWT claim {@code actor} (enriched
 * by {@code ActorCoreYowAuthTntAdapter}) or falls back to the JWT subject ({@code userId}).
 *
 * <p>The tenant ID remains as {@code @PathVariable} to preserve the URL structure
 * {@code /api/v1/tenants/{tenantId}/deliveries}, while the JWT tenant is used for
 * security validation. Both must match for tenant-scoped operations.
 *
 * @author MANFOUO Braun
 */
@Tag(name = "Delivery Lifecycle", description = "State machine transitions: pickup → transit → delivered")
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/deliveries")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class DeliveryController {

    /**
     * Audit 2026-12-25 (F4, LOG-001): the hand-over code is checked here, before the lifecycle moves. Optional (setter):
     * absent, nothing is checked (a module assembled without the product layer that issues the codes).
     */
    private com.yowyob.tiibntick.core.delivery.application.port.out.HandoverCodeGate codeGate;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setCodeGate(com.yowyob.tiibntick.core.delivery.application.port.out.HandoverCodeGate codeGate) {
        this.codeGate = codeGate;
    }

    private static final String STAFF_OVERRIDE = "delivery-admin:manage";

    private reactor.core.publisher.Mono<Void> requireCode(UUID tenantId, UUID deliveryId, TntUserIdentity who,
            com.yowyob.tiibntick.core.delivery.application.port.out.HandoverCodeGate.Step step, String code) {
        if (codeGate == null) {
            return reactor.core.publisher.Mono.empty();
        }
        if (who != null && who.permissions().contains(STAFF_OVERRIDE)) {
            return reactor.core.publisher.Mono.empty(); // platform staff: certified without the code, by their own account
        }
        return codeGate.require(tenantId, deliveryId, step, code);
    }

    private final DeliveryLifecycleUseCase lifecycleUseCase;
    private final DeliveryQueryUseCase queryUseCase;
    private final CreateDirectDeliveryUseCase createDirectDeliveryUseCase;
    private final PublicTrackingRateLimiter trackingRateLimiter;

    @Operation(summary = "Create a delivery directly, bypassing the announcement/marketplace flow",
               description = "For callers that already know sender/recipient/parcel and don't need a "
                           + "bidding step (e.g. an agency dispatching from a client intake).")
    @PostMapping
    @RequirePermission(resource = "delivery", action = "create-direct")
    public Mono<DeliveryDetailResponse> createDirect(
            @PathVariable UUID tenantId,
            @Valid @RequestBody CreateDirectDeliveryRequest req,
            @Parameter(hidden = true) @CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return com.yowyob.tiibntick.core.auth.application.port.in.IdentityGuard
                .requireForDeclaredValue(eligibility, ctx, req.declaredValue())
                .then(Mono.defer(() -> createDirectDeliveryUseCase.createDirect(req.toCommand(tenantId))))
                .map(DeliveryResponseMapper::toDetail);
    }

    private com.yowyob.tiibntick.core.auth.application.port.in.IAccountEligibility eligibility;

    /** D-368: optional; when present, a declared value above the administrator's threshold asks for a verified identity. */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setEligibility(com.yowyob.tiibntick.core.auth.application.port.in.IAccountEligibility eligibility) {
        this.eligibility = eligibility;
    }

    @Operation(summary = "Get delivery by ID")
    @GetMapping("/{deliveryId}")
    @RequirePermission(resource = "delivery", action = "view-ops")
    public Mono<DeliveryDetailResponse> getById(
            @PathVariable UUID tenantId,
            @PathVariable UUID deliveryId) {
        return queryUseCase.findDeliveryById(tenantId, deliveryId)
                .map(DeliveryResponseMapper::toDetail);
    }

    /**
     * Public tracking by the parcel code (D-136: the code is the parcel's and shows all its deliveries; D-137: masked
     * view — states, cities, times — and a rate limit per client IP). Codes printed before D-136 still resolve.
     */
    @Operation(summary = "Track a parcel by its tracking code (public, masked, rate-limited per IP)")
    @GetMapping("/track/{rawTrackingCode}")
    public Mono<PublicTrackingResponse> track(@PathVariable String rawTrackingCode,
                                              org.springframework.http.server.reactive.ServerHttpRequest request) {
        final String trackingCode = com.yowyob.tiibntick.core.delivery.domain.model.valueobject.TrackingCode
                .normalize(rawTrackingCode);
        String ip = PublicTrackingRateLimiter.clientIp(request.getHeaders().getFirst("X-Forwarded-For"),
                request.getRemoteAddress() != null && request.getRemoteAddress().getAddress() != null
                        ? request.getRemoteAddress().getAddress().getHostAddress() : null);
        return trackingRateLimiter.tryAcquire(ip).flatMap(allowed -> !allowed
                ? Mono.<PublicTrackingResponse>error(new org.springframework.web.server.ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS, "Too many tracking lookups, retry in a minute"))
                : queryUseCase.findHistoryByTrackingCode(trackingCode)
                        .collectList()
                        .flatMap(list -> list.isEmpty()
                                // no delivery yet: the parcel itself is trackable (shown as created)
                                ? queryUseCase.findParcelByTrackingCode(trackingCode)
                                        .map(parcel -> PublicTrackingResponse.ofParcelOnly(trackingCode, parcel))
                                : Mono.just(PublicTrackingResponse.of(trackingCode, list)))
                        .switchIfEmpty(Mono.error(new DeliveryNotFoundException(trackingCode))));
    }

    @Operation(summary = "List deliveries by sender")
    @GetMapping("/sender/{senderId}")
    @RequirePermission(resource = "delivery", action = "list-sender")
    public Flux<DeliveryDetailResponse> listBySender(
            @PathVariable UUID tenantId,
            @PathVariable UUID senderId) {
        return queryUseCase.findDeliveriesBySender(tenantId, senderId)
                .map(DeliveryResponseMapper::toDetail);
    }

    @Operation(summary = "List deliveries by delivery person")
    @GetMapping("/delivery-person/{deliveryPersonId}")
    @RequirePermission(resource = "delivery", action = "list-courier")
    public Flux<DeliveryDetailResponse> listByDeliveryPerson(
            @PathVariable UUID tenantId,
            @PathVariable UUID deliveryPersonId) {
        return queryUseCase.findDeliveriesByDeliveryPerson(tenantId, deliveryPersonId)
                .map(DeliveryResponseMapper::toDetail);
    }

    @Operation(summary = "List deliveries by status")
    @GetMapping("/status/{status}")
    @RequirePermission(resource = "delivery", action = "list-status")
    public Flux<DeliveryDetailResponse> listByStatus(
            @PathVariable UUID tenantId,
            @PathVariable DeliveryStatus status) {
        return queryUseCase.findDeliveriesByStatus(tenantId, status)
                .map(DeliveryResponseMapper::toDetail);
    }

    @Operation(summary = "Delivery person confirms parcel pickup")
    @PostMapping("/{deliveryId}/pickup")
    @RequirePermission(resource = "mission", action = "start")
    public Mono<DeliveryDetailResponse> confirmPickup(
            @PathVariable UUID tenantId,
            @PathVariable UUID deliveryId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestParam(required = false) String confirmationCode) {
        UUID deliveryPersonId = currentUser.userId();
        return requireCode(tenantId, deliveryId, currentUser,
                        com.yowyob.tiibntick.core.delivery.application.port.out.HandoverCodeGate.Step.PICKUP, confirmationCode)
                .then(Mono.defer(() -> lifecycleUseCase.confirmPickup(
                        new ConfirmPickupCommand(tenantId, deliveryId, deliveryPersonId))))
                .map(DeliveryResponseMapper::toDetail);
    }

    @Operation(summary = "Delivery person starts transit")
    @PostMapping("/{deliveryId}/transit/start")
    @RequirePermission(resource = "mission", action = "start")
    public Mono<DeliveryDetailResponse> startTransit(
            @PathVariable UUID tenantId,
            @PathVariable UUID deliveryId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @Valid @RequestBody(required = false) UpdateLocationRequest loc) {
        UUID deliveryPersonId = currentUser.userId();
        var coords = loc != null ? loc.toCoordinates() : null;
        return lifecycleUseCase.startTransit(
                        new StartTransitCommand(tenantId, deliveryId, deliveryPersonId, coords))
                .map(DeliveryResponseMapper::toDetail);
    }

    @Operation(summary = "Deposit parcel at a relay hub (row D7)")
    @PostMapping("/{deliveryId}/relay/{relayPointId}/deposit")
    @RequirePermission(resource = "delivery", action = "relay-handoff")
    public Mono<DeliveryDetailResponse> depositAtRelay(
            @PathVariable UUID tenantId,
            @PathVariable UUID deliveryId,
            @PathVariable UUID relayPointId,
            @RequestParam(required = false) UUID hubPackageEntryId,
            @RequestParam(required = false) Integer requestedStorageDays,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        UUID deliveryPersonId = currentUser.userId();
        return lifecycleUseCase.depositAtRelayHub(
                        new DepositAtRelayHubCommand(tenantId, deliveryId, deliveryPersonId, relayPointId,
                                hubPackageEntryId, requestedStorageDays))
                .map(DeliveryResponseMapper::toDetail);
    }

    @Operation(summary = "Resume transit from relay point")
    @PostMapping("/{deliveryId}/relay/resume")
    @RequirePermission(resource = "delivery", action = "relay-handoff")
    public Mono<DeliveryDetailResponse> resumeFromRelay(
            @PathVariable UUID tenantId,
            @PathVariable UUID deliveryId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        UUID deliveryPersonId = currentUser.userId();
        return lifecycleUseCase.resumeFromRelayHub(
                        new ResumeFromRelayHubCommand(tenantId, deliveryId, deliveryPersonId))
                .map(DeliveryResponseMapper::toDetail);
    }

    @Operation(summary = "Start the last leg towards the recipient (row D8)")
    @PostMapping("/{deliveryId}/out-for-delivery")
    @RequirePermission(resource = "mission", action = "start")
    public Mono<DeliveryDetailResponse> outForDelivery(
            @PathVariable UUID tenantId,
            @PathVariable UUID deliveryId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        UUID deliveryPersonId = currentUser.userId();
        return lifecycleUseCase.startFinalLeg(new StartFinalLegCommand(tenantId, deliveryId, deliveryPersonId))
                .map(DeliveryResponseMapper::toDetail);
    }

    @Operation(summary = "Update real-time delivery person location (Kalman ETA refinement)")
    @PostMapping("/{deliveryId}/location")
    @RequirePermission(resource = "location", action = "update")
    public Mono<EtaResponse> updateLocation(
            @PathVariable UUID tenantId,
            @PathVariable UUID deliveryId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @Valid @RequestBody UpdateLocationRequest req) {
        UUID deliveryPersonId = currentUser.userId();
        return lifecycleUseCase.updateLocation(
                        new UpdateDeliveryLocationCommand(tenantId, deliveryId,
                                deliveryPersonId, req.toCoordinates()))
                .map(DeliveryResponseMapper::toEtaResponse);
    }

    private CoreDeliveryProofService deliveryProofs;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setDeliveryProofs(CoreDeliveryProofService deliveryProofs) {
        this.deliveryProofs = deliveryProofs;
    }

    /**
     * D-371: the proof of the delivery kept by the Core (photo, signature, fingerprints, position of the courier at
     * the hand-over, author, instant). Read by the sender, the recipient, the courier and the dispute / support staff.
     */
    @Operation(summary = "Proof of delivery kept by the Core (sender, recipient, courier, dispute/support staff)")
    @GetMapping("/{deliveryId}/proof")
    public Mono<CoreDeliveryProofService.ProofView> proof(
            @PathVariable UUID tenantId,
            @PathVariable UUID deliveryId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        if (deliveryProofs == null) {
            return Mono.error(new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Proofs of delivery are not kept here"));
        }
        return deliveryProofs.read(tenantId, deliveryId, currentUser.userId(), currentUser.permissions());
    }

    @Operation(summary = "Mark delivery as completed")
    @PostMapping("/{deliveryId}/complete")
    @RequirePermission(resource = "mission", action = "complete")
    public Mono<DeliveryDetailResponse> complete(
            @PathVariable UUID tenantId,
            @PathVariable UUID deliveryId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestParam(required = false) String proofPhotoUrl,
            @RequestParam(required = false) String photoHash,
            @RequestParam(required = false) String signatureHash,
            @RequestParam(required = false) Double gpsLat,
            @RequestParam(required = false) Double gpsLng,
            @RequestParam(required = false) String confirmationCode,
            @RequestParam(required = false) UUID photoFileId,
            @RequestParam(required = false) String signatureUrl,
            @RequestParam(required = false) UUID signatureFileId) {
        UUID deliveryPersonId = currentUser.userId();
        return requireCode(tenantId, deliveryId, currentUser,
                        com.yowyob.tiibntick.core.delivery.application.port.out.HandoverCodeGate.Step.DELIVERY, confirmationCode)
                .then(Mono.defer(() -> lifecycleUseCase.completeDelivery(
                        new CompleteDeliveryCommand(tenantId, deliveryId, deliveryPersonId, proofPhotoUrl,
                                photoHash, signatureHash, gpsLat, gpsLng, photoFileId, signatureUrl,
                                signatureFileId, "CORE"))))
                .map(DeliveryResponseMapper::toDetail);
    }

    /**
     * Rows D9/D10: a failed hand-over attempt. {@code reason} is a {@code DeliveryFailureReason} attempt reason
     * ({@code CLIENT_*}); the delivery fails at once on {@code CLIENT_REFUSED_RECEPTION} or when the maximum is
     * reached. {@code POST /{id}/fail} is kept as an alias of the same operation.
     */
    @Operation(summary = "Record a failed hand-over attempt (rows D9/D10)")
    @PostMapping({"/{deliveryId}/attempts/failed", "/{deliveryId}/fail"})
    @RequirePermission(resource = "delivery", action = "fail")
    public Mono<DeliveryDetailResponse> fail(
            @PathVariable UUID tenantId,
            @PathVariable UUID deliveryId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestParam DeliveryFailureReason reason) {
        UUID deliveryPersonId = currentUser.userId();
        return lifecycleUseCase.recordFailedAttempt(
                        new RecordFailedAttemptCommand(tenantId, deliveryId, deliveryPersonId, reason))
                .map(DeliveryResponseMapper::toDetail);
    }

    @Operation(summary = "Cancel a delivery")
    @PostMapping("/{deliveryId}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequirePermission(resource = "delivery", action = "cancel-order")
    public Mono<Void> cancel(
            @PathVariable UUID tenantId,
            @PathVariable UUID deliveryId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestParam String reason) {

        UUID requesterId = currentUser.userId();
        return lifecycleUseCase.cancelDelivery(
                        new CancelDeliveryCommand(tenantId, deliveryId, requesterId, reason))
                .then();
    }

    // ── : FreelancerOrg endpoints ─────────────────────────────────────────

    /**
     * Assigns a FreelancerOrganization as the executor of this delivery.
     *
     * POST /api/v1/tenants/{tenantId}/deliveries/{deliveryId}/assign-freelancer
     */
    @Operation(summary = "Assign a FreelancerOrg to execute a delivery ()",
               description = "Sets the FreelancerOrg and role (OWNER/SUB_DELIVERER) for this delivery. "
                           + "Updates platform to FREELANCER.")
    @PostMapping("/{deliveryId}/assign-freelancer")
    @RequirePermission(resource = "freelancer-org", action = "assign")
    public Mono<DeliveryDetailResponse> assignFreelancerOrg(
            @PathVariable UUID tenantId,
            @PathVariable UUID deliveryId,
            @RequestParam String freelancerOrgId,
            @RequestParam(defaultValue = "OWNER") FreelancerRole freelancerRole) {

        return lifecycleUseCase.assignToFreelancerOrg(
                new AssignFreelancerOrgCommand(deliveryId, tenantId, freelancerOrgId, freelancerRole))
                .map(DeliveryResponseMapper::toDetail);
    }

    /**
     * Lists deliveries assigned to a specific FreelancerOrg.
     *
     * GET /api/v1/tenants/{tenantId}/deliveries/by-freelancer?orgId=...
     */
    @Operation(summary = "List deliveries by FreelancerOrg ()",
               description = "Returns all deliveries assigned to the given FreelancerOrg.")
    @GetMapping("/by-freelancer")
    @RequirePermission(resource = "freelancer-org", action = "read")
    public reactor.core.publisher.Flux<DeliveryDetailResponse> listByFreelancerOrg(
            @PathVariable UUID tenantId,
            @RequestParam String orgId) {

        // audit 2026-12-25 (LOG-006): only this tenant's deliveries, whatever organisation id is asked for
        return queryUseCase.listByFreelancerOrgId(orgId)
                .filter(d -> tenantId.equals(d.getTenantId()))
                .map(DeliveryResponseMapper::toDetail);
    }
}
