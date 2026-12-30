package com.yowyob.tiibntick.core.dispute.infrastructure.adapter.in.rest;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.dispute.application.port.inbound.IDisputeQueryUseCase;
import com.yowyob.tiibntick.core.dispute.application.port.inbound.IEvidenceUseCase;
import com.yowyob.tiibntick.core.dispute.application.query.GetDisputeQuery;
import com.yowyob.tiibntick.core.dispute.domain.model.DisputeId;
import com.yowyob.tiibntick.core.dispute.infrastructure.adapter.in.rest.dto.request.DisputeRequests;
import com.yowyob.tiibntick.core.dispute.infrastructure.adapter.in.rest.dto.response.DisputeResponses;
import com.yowyob.tiibntick.core.dispute.infrastructure.adapter.in.rest.mapper.DisputeRestMapper;
import com.yowyob.tiibntick.core.roles.domain.exception.TntRoleException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * REST controller for evidence management on disputes.
 *
 * <p>Allows parties to submit evidence (photos, GPS traces, blockchain proofs),
 * and mediators to verify evidence records. Integrates with tnt-trust for
 * blockchain anchoring when required.
 *
 * <p>Tenant isolation via {@code @CurrentUser TntUserIdentity} (Audit n°7 · #4
 * remediation, 2026-07-18) — see {@link DisputeController} javadoc for the full
 * rationale (JWT or platform Client-Id/Api-Key, never a raw header).
 *
 * <p>Actor identity for mediator actions is resolved from {@code @CurrentUser}, not
 * the previously client-supplied {@code X-Actor-ID} header — the same forgery class
 * already fixed once for {@code X-Tenant-ID} was still open here (Go-Freelancer
 * integration hardening).
 *
 * @author MANFOUO Braun
 */
@RestController
@RequestMapping("/api/v1/disputes/{disputeId}/evidences")
@Tag(name = "Evidence Management", description = "Submit, list, and verify evidence on a dispute")
public class EvidenceController {

    private final IEvidenceUseCase evidenceUseCase;
    private final IDisputeQueryUseCase queryUseCase;

    public EvidenceController(IEvidenceUseCase evidenceUseCase, IDisputeQueryUseCase queryUseCase) {
        this.evidenceUseCase = evidenceUseCase;
        this.queryUseCase = queryUseCase;
    }

    /** Completes only when the caller may see the dispute (party or mediator); otherwise 404 as for a missing one. */
    private Mono<Void> assertCanSee(TntUserIdentity currentUser, String disputeId) {
        if (isPrivileged(currentUser)) {
            return Mono.empty();
        }
        String requesterId = currentUser.userId() != null ? currentUser.userId().toString() : null;
        return queryUseCase.getDispute(new GetDisputeQuery(
                        DisputeId.of(disputeId), null, requesterId, false))
                .then();
    }

    private boolean isPrivileged(TntUserIdentity currentUser) {
        return currentUser.hasPermission("dispute", "resolve");
    }

    // =========================================================================
    // SUBMIT EVIDENCE — POST /api/v1/disputes/{disputeId}/evidences
    // =========================================================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Submit evidence to a dispute",
            description = "Supports PHOTO, VIDEO, DOCUMENT, GPS_TRACE, BLOCKCHAIN_PROOF, SIGNATURE_RECORD evidence types. "
                    + "Blockchain-eligible types are automatically anchored via tnt-trust.")
    public Mono<DisputeResponses.DisputeDetailResponse> submitEvidence(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @PathVariable String disputeId,
            @Valid @RequestBody DisputeRequests.AddEvidenceRequest request) {
        String self = currentUser.userId() != null ? currentUser.userId().toString() : null;
        if (!isPrivileged(currentUser) && (request.submittedBy() == null || !request.submittedBy().equals(self))) {
            throw TntRoleException.forbidden("dispute", "create");
        }
        return assertCanSee(currentUser, disputeId)
                .then(Mono.defer(() -> DisputeTenantScope.commandTenant(currentUser, queryUseCase, disputeId)
                        .flatMap(tenantId -> evidenceUseCase.submitEvidence(
                                DisputeRestMapper.toCommand(request, disputeId, tenantId)))))
                .map(d -> DisputeRestMapper.toDetailResponse(d, isPrivileged(currentUser)));
    }

    // =========================================================================
    // LIST EVIDENCES — GET /api/v1/disputes/{disputeId}/evidences
    // =========================================================================

    @GetMapping
    @Operation(summary = "List all evidence records for a dispute")
    public Flux<DisputeResponses.EvidenceResponse> getEvidences(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @PathVariable String disputeId) {
        return assertCanSee(currentUser, disputeId)
                .thenMany(Flux.defer(() -> DisputeTenantScope.commandTenant(currentUser, queryUseCase, disputeId)
                        .flatMapMany(tenantId -> evidenceUseCase.getEvidenceForDispute(DisputeId.of(disputeId), tenantId))))
                .map(DisputeRestMapper::toEvidenceResponse);
    }

    // =========================================================================
    // REQUEST EVIDENCE — POST /api/v1/disputes/{disputeId}/evidences/request
    // =========================================================================

    @PostMapping("/request")
    @Operation(summary = "Request additional evidence from a party",
            description = "Moves the dispute to AWAITING_EVIDENCE status and notifies the specified party.")
    public Mono<DisputeResponses.DisputeDetailResponse> requestEvidence(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @PathVariable String disputeId,
            @Valid @RequestBody DisputeRequests.RequestEvidenceRequest request) {
        String actorId = currentUser.userId() != null ? currentUser.userId().toString() : null;
        return DisputeTenantScope.commandTenant(currentUser, queryUseCase, disputeId)
                .flatMap(tenantId -> evidenceUseCase.requestEvidence(
                        DisputeRestMapper.toCommand(request, disputeId, tenantId, actorId)))
                .map(d -> DisputeRestMapper.toDetailResponse(d, true));
    }

    // =========================================================================
    // VERIFY EVIDENCE — PUT /api/v1/disputes/{disputeId}/evidences/{evidenceId}/verify
    // =========================================================================

    @PutMapping("/{evidenceId}/verify")
    @Operation(summary = "Verify a piece of evidence (mediator action)",
            description = "Marks evidence as mediator-verified. Triggers blockchain anchoring if not already done.")
    public Mono<DisputeResponses.EvidenceResponse> verifyEvidence(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @PathVariable String disputeId,
            @PathVariable String evidenceId,
            @Valid @RequestBody DisputeRequests.VerifyEvidenceRequest request) {
        String mediatorId = currentUser.userId() != null ? currentUser.userId().toString() : request.mediatorId();
        return DisputeTenantScope.commandTenant(currentUser, queryUseCase, disputeId)
                .flatMap(tenantId -> evidenceUseCase.verifyEvidence(DisputeId.of(disputeId), evidenceId, mediatorId, tenantId))
                .map(DisputeRestMapper::toEvidenceResponse);
    }
}
