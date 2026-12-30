package com.yowyob.tiibntick.core.dispute.infrastructure.adapter.in.rest;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.dispute.application.command.StartMediationCommand;
import com.yowyob.tiibntick.core.dispute.application.port.inbound.IDisputeCommandUseCase;
import com.yowyob.tiibntick.core.dispute.domain.model.DisputeId;
import com.yowyob.tiibntick.core.dispute.infrastructure.adapter.in.rest.dto.request.DisputeRequests;
import com.yowyob.tiibntick.core.dispute.infrastructure.adapter.in.rest.dto.response.DisputeResponses;
import com.yowyob.tiibntick.core.dispute.infrastructure.adapter.in.rest.mapper.DisputeRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

/**
 * REST controller for mediation and arbitration actions on disputes.
 *
 * <p>Exposes mediator-scoped operations: start mediation, issue a ruling,
 * escalate to arbitration. Access is restricted by {@code @RequirePermission(dispute:resolve)}
 * on the application service layer — a bare {@code FREELANCER}/{@code CLIENT} JWT cannot
 * reach these endpoints (Go-Freelancer integration hardening).
 *
 * <p>Tenant isolation via {@code @CurrentUser TntUserIdentity} (Audit n°7 · #4
 * remediation, 2026-07-18) — see {@link DisputeController} javadoc for the full
 * rationale (JWT or platform Client-Id/Api-Key, never a raw header). Mediator identity
 * is likewise resolved from {@code @CurrentUser}, not the previously client-supplied
 * {@code X-Actor-ID} header.
 *
 * @author MANFOUO Braun
 */
@RestController
@RequestMapping("/api/v1/disputes/{disputeId}/mediation")
@Tag(name = "Mediation & Arbitration", description = "Mediator actions: start mediation, issue ruling, escalate to arbitration")
public class MediationController {

    private final IDisputeCommandUseCase commandUseCase;
    private final com.yowyob.tiibntick.core.dispute.application.port.inbound.IDisputeQueryUseCase queryUseCase;

    public MediationController(IDisputeCommandUseCase commandUseCase) {
        this(commandUseCase, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public MediationController(IDisputeCommandUseCase commandUseCase,
                               com.yowyob.tiibntick.core.dispute.application.port.inbound.IDisputeQueryUseCase queryUseCase) {
        this.commandUseCase = commandUseCase;
        this.queryUseCase = queryUseCase;
    }

    private Mono<String> tenantOf(TntUserIdentity currentUser, String disputeId) {
        return DisputeTenantScope.commandTenant(currentUser, queryUseCase, disputeId);
    }

    // =========================================================================
    // START MEDIATION — POST /api/v1/disputes/{disputeId}/mediation/start
    // =========================================================================

    @PostMapping("/start")
    @Operation(summary = "Start the formal mediation phase",
            description = "Transitions the dispute from UNDER_INVESTIGATION to MEDIATION_IN_PROGRESS. "
                    + "Requires an assigned mediator.")
    public Mono<DisputeResponses.DisputeDetailResponse> startMediation(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @PathVariable String disputeId) {
        String mediatorId = currentUser.userId() != null ? currentUser.userId().toString() : null;
        return tenantOf(currentUser, disputeId)
                .flatMap(tenantId -> commandUseCase.startMediation(
                        new StartMediationCommand(DisputeId.of(disputeId), tenantId, mediatorId)))
                .map(d -> DisputeRestMapper.toDetailResponse(d, true));
    }

    // =========================================================================
    // RULE — POST /api/v1/disputes/{disputeId}/mediation/rule
    // =========================================================================

    @PostMapping("/rule")
    @Operation(summary = "Issue a ruling on the dispute",
            description = "Records the mediator's decision. If compensation is required, "
                    + "the dispute transitions to PENDING_COMPENSATION and triggers tnt-billing-wallet.")
    public Mono<DisputeResponses.DisputeDetailResponse> rule(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @PathVariable String disputeId,
            @Valid @RequestBody DisputeRequests.RuleDisputeRequest request) {
        String ruledBy = currentUser.userId() != null ? currentUser.userId().toString() : null;
        return tenantOf(currentUser, disputeId)
                .flatMap(tenantId -> commandUseCase.ruleDispute(
                        DisputeRestMapper.toCommand(request, disputeId, tenantId, ruledBy)))
                .map(d -> DisputeRestMapper.toDetailResponse(d, true));
    }

    // =========================================================================
    // ESCALATE — POST /api/v1/disputes/{disputeId}/mediation/escalate
    // =========================================================================

    @PostMapping("/escalate")
    @Operation(summary = "Escalate the dispute to arbitration",
            description = "Used for complex cases, fraud suspicion, or when mediation fails. "
                    + "Moves to PENDING_ARBITRATION and notifies the assigned arbitrator.")
    public Mono<DisputeResponses.DisputeDetailResponse> escalate(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @PathVariable String disputeId,
            @Valid @RequestBody DisputeRequests.EscalateDisputeRequest request) {
        // the escalation is attributed to the authenticated mediator, never to a name taken from the payload
        String escalatedBy = currentUser.userId() != null ? currentUser.userId().toString() : request.escalatedBy();
        DisputeRequests.EscalateDisputeRequest attributed =
                new DisputeRequests.EscalateDisputeRequest(escalatedBy, request.reason(), request.assignedTo());
        return tenantOf(currentUser, disputeId)
                .flatMap(tenantId -> commandUseCase.escalateDispute(
                        DisputeRestMapper.toCommand(attributed, disputeId, tenantId)))
                .map(d -> DisputeRestMapper.toDetailResponse(d, true));
    }
}
