package com.yowyob.tiibntick.core.dispute.infrastructure.adapter.in.rest;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.core.dispute.domain.enums.ClaimantType;
import com.yowyob.tiibntick.core.dispute.application.command.OpenDisputeCommand;
import com.yowyob.tiibntick.core.dispute.application.port.outbound.IDisputeParcelPort;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.dispute.application.command.OpenDisputeAgainstFreelancerOrgCommand;
import com.yowyob.tiibntick.core.dispute.application.port.inbound.IDisputeCommandUseCase;
import com.yowyob.tiibntick.core.dispute.application.port.inbound.IDisputeQueryUseCase;
import com.yowyob.tiibntick.core.dispute.application.port.outbound.IDisputeParticipationPort;
import com.yowyob.tiibntick.core.dispute.application.query.GetDisputeQuery;
import com.yowyob.tiibntick.core.dispute.application.query.ListDisputesQuery;
import com.yowyob.tiibntick.core.dispute.domain.enums.DisputeCategory;
import com.yowyob.tiibntick.core.dispute.domain.enums.DisputePriority;
import com.yowyob.tiibntick.core.dispute.domain.enums.DisputeStatus;
import com.yowyob.tiibntick.core.dispute.domain.model.DisputeId;
import com.yowyob.tiibntick.core.dispute.infrastructure.adapter.in.rest.dto.request.DisputeRequests;
import com.yowyob.tiibntick.core.dispute.infrastructure.adapter.in.rest.dto.response.DisputeResponses;
import com.yowyob.tiibntick.core.dispute.infrastructure.adapter.in.rest.mapper.DisputeRestMapper;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import com.yowyob.tiibntick.core.roles.domain.exception.TntRoleException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;

/**
 * REST controller for dispute management operations.
 *
 * <p>Exposes the dispute lifecycle API consumed by all TiiBnTick platforms
 * (Agency, Go, Link, Point, Freelancer, Market) via the tnt-bootstrap BFF, and called
 * server-to-server by {@code coreBackend/tnt-agency-back-core} (Kafka-driven flows with
 * no end-user session to forward a JWT from).
 *
 * <p>Tenant isolation is enforced via {@code @CurrentUser TntUserIdentity} (Audit n°7 · #4
 * remediation, 2026-07-18) — never the client-supplied {@code X-Tenant-ID} header, which
 * any caller could previously forge to read/write another tenant's disputes. The identity
 * is resolved from either an end-user JWT or, for the internal agency-back-core caller,
 * a platform Client-Id/Api-Key call scoped to {@code DISPUTE:*} (see
 * {@code tnt-platform-gateway-core}'s {@code TntPlatformGatewaySecurityConfig}
 * {@code @Order(11)} chain) — {@code TntUserIdentity} carries the correctly-resolved
 * tenant either way, so this controller needs no branching logic of its own.
 *
 * <p>Role/ownership enforcement: {@code @RequirePermission(resource = "dispute", ...)}
 * on the application service layer (Go-Freelancer integration hardening) replaces the
 * former class-wide {@code @PreAuthorize("isAuthenticated()")}, which only rejected
 * anonymous callers and left every authenticated role (including a bare freelancer JWT)
 * able to call mediator-tier actions on any tenant's dispute. Non-privileged callers
 * (no {@code dispute:resolve}) are additionally restricted to disputes where they are
 * the claimant or respondent, enforced in {@code DisputeQueryService}/{@code DisputeCommandService}.
 *
 * @author MANFOUO Braun
 */
@RestController
@RequestMapping("/api/v1/disputes")
@Tag(name = "Dispute Management", description = "Full dispute lifecycle: open, investigate, mediate, rule, compensate, close")
public class DisputeController {

    private final IDisputeCommandUseCase commandUseCase;
    private final IDisputeQueryUseCase queryUseCase;

    /**
     * Refuses until a layer that knows the deliveries provides the real check: a missing wiring must close the door,
     * not open it to every account (audit 2026-12-25, LOG-019). Privileged callers never go through this port.
     */
    private IDisputeParticipationPort participation = (tenant, mission, actor, org) -> Mono.just(false);

    /** Parties of a core parcel (lot L4, [E]); absent → the mission-based participation check only. */
    private IDisputeParcelPort parcels;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setParcels(IDisputeParcelPort parcels) {
        this.parcels = parcels;
    }

    public DisputeController(IDisputeCommandUseCase commandUseCase, IDisputeQueryUseCase queryUseCase) {
        this.commandUseCase = commandUseCase;
        this.queryUseCase = queryUseCase;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setParticipation(IDisputeParticipationPort participation) {
        if (participation != null) {
            this.participation = participation;
        }
    }

    /** A non-mediator may only open a dispute on a mission they took part in. */
    private <T> Mono<T> ifParticipant(TntUserIdentity currentUser, String tenant, String missionId,
                                      java.util.function.Supplier<Mono<T>> action) {
        if (isPrivileged(currentUser)) {
            return action.get();
        }
        String org = currentUser.organizationId() != null ? currentUser.organizationId().toString() : null;
        return participation.isParticipant(tenant, missionId,
                        currentUser.userId().toString(), org)
                .flatMap(ok -> ok ? action.get() : Mono.error(TntRoleException.forbidden("dispute", "create")));
    }

    /**
     * Who may open a dispute (spec §1.4 [E], lot L4): the support ({@code dispute:resolve}) always; otherwise the caller
     * must be, for the claimant type he declares, a party of the parcel — CLIENT = its sender, RECIPIENT = its
     * recipient actor, FREELANCER/PERMANENT_DELIVERER = an assigned courier (or his organisation), HUB_OPERATOR = the
     * organisation of the relay holding it or receiving it; AGENCY_MANAGER keeps the mission check; SYSTEM is the
     * support's. A dispute not on a core parcel keeps the mission check.
     */
    <T> Mono<T> ifClaimantMayOpen(TntUserIdentity currentUser, ClaimantType claimantType, String packageId,
                                  String missionId, java.util.function.Supplier<Mono<T>> action) {
        return ifClaimantMayOpen(currentUser, currentUser.tenantId().toString(), claimantType, packageId, missionId,
                action);
    }

    <T> Mono<T> ifClaimantMayOpen(TntUserIdentity currentUser, String tenant, ClaimantType claimantType,
                                  String packageId, String missionId, java.util.function.Supplier<Mono<T>> action) {
        if (isPrivileged(currentUser)) {
            return action.get();
        }
        if (claimantType == null || claimantType == ClaimantType.SYSTEM) {
            return Mono.error(TntRoleException.forbidden("dispute", "create"));
        }
        if (parcels == null || claimantType == ClaimantType.AGENCY_MANAGER) {
            return ifParticipant(currentUser, tenant, missionId, action);
        }
        String actor = currentUser.userId() != null ? currentUser.userId().toString() : null;
        String org = currentUser.organizationId() != null ? currentUser.organizationId().toString() : null;
        return parcels.resolveParcel(tenant, packageId, missionId)
                .flatMap(parcelId -> parcels.parties(tenant, parcelId))
                .map(parties -> java.util.Optional.of(isParty(parties, claimantType, actor, org)))
                .defaultIfEmpty(java.util.Optional.empty())
                .flatMap(verdict -> verdict.isEmpty() ? ifParticipant(currentUser, tenant, missionId, action)
                        : verdict.get() ? action.get()
                        : Mono.error(TntRoleException.forbidden("dispute", "create")));
    }

    static boolean isParty(IDisputeParcelPort.Parties p, ClaimantType type, String actorId, String orgId) {
        String org = orgId != null ? orgId.toLowerCase() : null;
        return switch (type) {
            case CLIENT -> actorId != null && p.senderIds().contains(actorId);
            case RECIPIENT -> actorId != null && p.recipientActorIds().contains(actorId);
            case FREELANCER, PERMANENT_DELIVERER -> (actorId != null && p.courierActorIds().contains(actorId))
                    || (org != null && p.courierOrgIds().contains(org));
            case HUB_OPERATOR -> org != null && p.relayOrgIds().contains(org);
            case AGENCY_MANAGER, SYSTEM -> false;
        };
    }

    private boolean isPrivileged(TntUserIdentity currentUser) {
        return DisputeTenantScope.isPrivileged(currentUser);
    }

    private boolean isPlatformAdmin(TntUserIdentity currentUser) {
        return DisputeTenantScope.isPlatformAdmin(currentUser);
    }

    private String readScope(TntUserIdentity currentUser) {
        return DisputeTenantScope.readScope(currentUser);
    }

    private String orgScope(TntUserIdentity currentUser) {
        return DisputeTenantScope.orgScope(currentUser);
    }

    private Mono<String> commandTenant(TntUserIdentity currentUser, String disputeId) {
        return DisputeTenantScope.commandTenant(currentUser, queryUseCase, disputeId);
    }

    /**
     * The tenant a new dispute is stored under: the one of the delivery it is about, so that its parties find it
     * whatever their token. A tenant's manager keeps their own tenant; with no delivery to resolve, so does anyone.
     */
    private Mono<String> openTenant(TntUserIdentity currentUser, String missionId) {
        String own = currentUser.tenantId().toString();
        if (parcels == null || missionId == null || missionId.isBlank()
                || (isPrivileged(currentUser) && !isPlatformAdmin(currentUser))) {
            return Mono.just(own);
        }
        return parcels.resolveTenant(missionId).defaultIfEmpty(own);
    }

    /** Non-privileged callers may only act as themselves — reject impersonation attempts. */
    private void assertActingAsSelf(TntUserIdentity currentUser, String actorIdInPayload) {
        String self = currentUser.userId() != null ? currentUser.userId().toString() : null;
        if (!isPrivileged(currentUser) && (actorIdInPayload == null || !actorIdInPayload.equals(self))) {
            throw TntRoleException.forbidden("dispute", "create");
        }
    }

    /** An organisation's disputes are for its own members and for mediators. */
    private void assertOrgAccess(TntUserIdentity currentUser, String orgId) {
        boolean member = currentUser.organizationId() != null
                && currentUser.organizationId().toString().equalsIgnoreCase(orgId);
        if (!isPrivileged(currentUser) && !member) {
            throw TntRoleException.forbidden("dispute", "read");
        }
    }

    // =========================================================================
    // OPEN — POST /api/v1/disputes
    // =========================================================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Open a new dispute",
            description = "Opens a dispute for a logistic incident. Validates no duplicate exists for the same package.")
    public Mono<DisputeResponses.DisputeOpenedResponse> openDispute(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @Valid @RequestBody DisputeRequests.OpenDisputeRequest request) {
        assertActingAsSelf(currentUser, request.claimantId());
        return openTenant(currentUser, request.missionId())
                .flatMap(tenantId -> {
                    OpenDisputeCommand command = DisputeRestMapper.toCommand(request, tenantId);
                    return ifClaimantMayOpen(currentUser, tenantId, command.claimantType(), command.packageId(),
                            command.missionId(), () -> commandUseCase.openDispute(command));
                })
                .map(DisputeRestMapper::toOpenedResponse);
    }

    // =========================================================================
    // GET — GET /api/v1/disputes/{id}
    // =========================================================================

    @GetMapping("/{id}")
    @Operation(summary = "Get dispute by ID", description = "Returns full dispute details including evidences, resolution, and SLA status.")
    public Mono<DisputeResponses.DisputeDetailResponse> getDispute(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @PathVariable String id) {
        String tenantId = readScope(currentUser);
        String requesterId = currentUser.userId() != null ? currentUser.userId().toString() : null;
        boolean privileged = isPrivileged(currentUser);
        return queryUseCase.getDispute(new GetDisputeQuery(DisputeId.of(id), tenantId, requesterId, privileged))
                .map(d -> DisputeRestMapper.toDetailResponse(d, privileged));
    }

    // =========================================================================
    // GET by reference — GET /api/v1/disputes/by-reference/{ref}
    // =========================================================================

    @GetMapping("/by-reference/{reference}")
    @Operation(summary = "Get dispute by reference code",
            description = "Finds a dispute using its human-readable reference (e.g. DSP-202601-00042).")
    public Mono<DisputeResponses.DisputeDetailResponse> getByReference(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @PathVariable String reference) {
        String tenantId = readScope(currentUser);
        String requesterId = currentUser.userId() != null ? currentUser.userId().toString() : null;
        boolean privileged = isPrivileged(currentUser);
        return queryUseCase.getByReference(reference, tenantId, requesterId, privileged)
                .map(d -> DisputeRestMapper.toDetailResponse(d, privileged));
    }

    // =========================================================================
    // LIST — GET /api/v1/disputes
    // =========================================================================

    @GetMapping
    @Operation(summary = "List disputes with filters and pagination")
    public Mono<DisputeResponses.DisputePageResponse> listDisputes(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String claimantId,
            @RequestParam(required = false) String respondentId,
            @RequestParam(required = false) String missionId,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String tenantId = readScope(currentUser);
        String requesterId = currentUser.userId() != null ? currentUser.userId().toString() : null;

        ListDisputesQuery query = new ListDisputesQuery(
                tenantId,
                requesterId,
                parseEnum(DisputeStatus.class, status, "status"),
                parseEnum(DisputePriority.class, priority, "priority"),
                parseEnum(DisputeCategory.class, category, "category"),
                claimantId,
                respondentId,
                missionId,
                parseDate(from, "from"),
                parseDate(to, "to"),
                page,
                size,
                isPrivileged(currentUser),
                q);


        return queryUseCase.listDisputes(query)
                .map(result -> new DisputeResponses.DisputePageResponse(
                        result.content().stream().map(DisputeRestMapper::toSummaryResponse).toList(),
                        result.page(),
                        result.size(),
                        result.totalElements(),
                        result.hasNextPage(),
                        result.hasPreviousPage()));
    }

    // =========================================================================
    // LIST by claimant — GET /api/v1/disputes/by-claimant/{claimantId}
    // =========================================================================

    @GetMapping("/by-claimant/{claimantId}")
    @Operation(summary = "Get all active disputes for a claimant")
    public Flux<DisputeResponses.DisputeSummaryResponse> getByClaimant(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @PathVariable String claimantId) {
        String tenantId = readScope(currentUser);
        String requesterId = currentUser.userId() != null ? currentUser.userId().toString() : null;
        return queryUseCase.getDisputesByClaimant(claimantId, tenantId, requesterId, isPrivileged(currentUser))
                .map(DisputeRestMapper::toSummaryResponse);
    }

    // =========================================================================
    // ASSIGN MEDIATOR — PUT /api/v1/disputes/{id}/mediator
    // =========================================================================

    @PutMapping("/{id}/mediator")
    @Operation(summary = "Assign a mediator to a dispute")
    public Mono<DisputeResponses.DisputeDetailResponse> assignMediator(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @PathVariable String id,
            @Valid @RequestBody DisputeRequests.AssignMediatorRequest request) {
        return commandTenant(currentUser, id)
                .flatMap(tenantId -> commandUseCase.assignMediator(DisputeRestMapper.toCommand(request, id, tenantId)))
                .map(d -> DisputeRestMapper.toDetailResponse(d, true));
    }

    // =========================================================================
    // ADD COMMENT — POST /api/v1/disputes/{id}/comments
    // =========================================================================

    @PostMapping("/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Post a comment on the dispute thread")
    public Mono<DisputeResponses.DisputeDetailResponse> addComment(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @PathVariable String id,
            @Valid @RequestBody DisputeRequests.AddCommentRequest request) {
        assertActingAsSelf(currentUser, request.authorId());
        boolean privileged = isPrivileged(currentUser);
        // A party may only write on a dispute it can see, as its own side, never as an internal note.
        Mono<DisputeRequests.AddCommentRequest> safeRequest = privileged
                ? Mono.just(request)
                : queryUseCase.getDispute(new GetDisputeQuery(DisputeId.of(id), null, request.authorId(), false))
                        .map(d -> new DisputeRequests.AddCommentRequest(
                                request.authorId(),
                                request.authorId().equals(d.getClaimantId()) ? "CLAIMANT" : "RESPONDENT",
                                request.content(),
                                false));
        return safeRequest
                .flatMap(r -> commandTenant(currentUser, id)
                        .flatMap(tenantId -> commandUseCase.addComment(DisputeRestMapper.toCommand(r, id, tenantId))))
                .map(d -> DisputeRestMapper.toDetailResponse(d, privileged));
    }

    // =========================================================================
    // WITHDRAW — DELETE /api/v1/disputes/{id}
    // =========================================================================

    @DeleteMapping("/{id}")
    @Operation(summary = "Withdraw a dispute (claimant action)")
    public Mono<DisputeResponses.DisputeDetailResponse> withdraw(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @PathVariable String id,
            @Valid @RequestBody DisputeRequests.WithdrawDisputeRequest request) {
        assertActingAsSelf(currentUser, request.claimantId());
        return commandTenant(currentUser, id)
                .flatMap(tenantId -> commandUseCase.withdrawDispute(DisputeRestMapper.toCommand(request, id, tenantId)))
                .map(DisputeRestMapper::toDetailResponse);
    }

    // =========================================================================
    // CLOSE — POST /api/v1/disputes/{id}/close
    // =========================================================================

    @PostMapping("/{id}/close")
    @Operation(summary = "Administratively close a dispute")
    public Mono<DisputeResponses.DisputeDetailResponse> closeDispute(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @PathVariable String id,
            @Valid @RequestBody DisputeRequests.CloseDisputeRequest request) {
        // the closure is attributed to the authenticated mediator, never to a name taken from the payload
        String closedBy = currentUser.userId() != null ? currentUser.userId().toString() : request.closedBy();
        DisputeRequests.CloseDisputeRequest attributed =
                new DisputeRequests.CloseDisputeRequest(request.closureType(), request.summary(), closedBy);
        return commandTenant(currentUser, id)
                .flatMap(tenantId -> commandUseCase.closeDispute(DisputeRestMapper.toCommand(attributed, id, tenantId)))
                .map(d -> DisputeRestMapper.toDetailResponse(d, true));
    }

    // =========================================================================
    // PROCESS COMPENSATION — POST /api/v1/disputes/{id}/compensation
    // =========================================================================

    @PostMapping("/{id}/compensation")
    @Operation(summary = "Mark compensation as processed after payment confirmation")
    public Mono<DisputeResponses.DisputeDetailResponse> processCompensation(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @PathVariable String id,
            @Valid @RequestBody DisputeRequests.ProcessCompensationRequest request) {
        return commandTenant(currentUser, id)
                .flatMap(tenantId -> commandUseCase.processCompensation(
                        DisputeRestMapper.toCommand(request, id, tenantId)))
                .map(d -> DisputeRestMapper.toDetailResponse(d, true));
    }

    // =========================================================================
    // PAY COMPENSATION — POST /api/v1/disputes/{id}/compensation/pay (lot L4, spec §4.3)
    // =========================================================================

    @PostMapping("/{id}/compensation/pay")
    @RequirePermission(resource = "dispute", action = "resolve")
    @Operation(summary = "Pay the compensation from the Kernel fund (retry after a failure)",
            description = "PENDING_COMPENSATION → COMPENSATED (LT9). 503 COMPENSATION_UNAVAILABLE until the Kernel "
                    + "fund is wired (lot L5); 409 COMPENSATION_FUND_INSUFFICIENT; the dispute stays pending.")
    public Mono<DisputeResponses.DisputeDetailResponse> payCompensation(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @PathVariable String id) {
        if (!isPrivileged(currentUser)) {
            throw TntRoleException.forbidden("dispute", "resolve");
        }
        return commandTenant(currentUser, id)
                .flatMap(tenantId -> commandUseCase.payCompensation(DisputeId.of(id), tenantId))
                .map(d -> DisputeRestMapper.toDetailResponse(d, true));
    }
    // ── : FreelancerOrg dispute endpoints ─────────────────────────────────

    /**
     * POST /disputes/freelancer-org
     * Opens a dispute specifically against a FreelancerOrganization.
     */
    @PostMapping("/freelancer-org")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Open a dispute against a FreelancerOrg",
        description = " — Opens a dispute targeting a FreelancerOrganization as the respondent. "
                    + "Optionally tracks the sub-deliverer who executed the disputed delivery.")
    public Mono<DisputeResponses.DisputeDetailResponse> openDisputeAgainstFreelancerOrg(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @Valid @RequestBody OpenDisputeAgainstFreelancerOrgCommand cmd) {
        assertActingAsSelf(currentUser, cmd.claimantId());
        return openTenant(currentUser, cmd.missionId())
                .flatMap(tenantId -> {
                    OpenDisputeAgainstFreelancerOrgCommand tenantSafeCmd = new OpenDisputeAgainstFreelancerOrgCommand(
                            tenantId, cmd.claimantId(), cmd.claimantType(), cmd.freelancerOrgId(),
                            cmd.freelancerOrgOwnerId(), cmd.impliedSubDelivererId(), cmd.cause(), cmd.category(),
                            cmd.priority(), cmd.missionId(), cmd.packageId(), cmd.trackingCode(), cmd.description());
                    return ifClaimantMayOpen(currentUser, tenantId, cmd.claimantType(), cmd.packageId(),
                            cmd.missionId(), () -> commandUseCase.openAgainstFreelancerOrg(tenantSafeCmd));
                })
                .map(DisputeRestMapper::toDetailResponse);
    }

    /**
     * GET /disputes/freelancer-org/{orgId}?status=...
     * Lists all disputes against a FreelancerOrg.
     */
    @GetMapping("/freelancer-org/{orgId}")
    @Operation(summary = "List disputes against a FreelancerOrg")
    public Flux<DisputeResponses.DisputeSummaryResponse> getDisputesByFreelancerOrg(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @PathVariable String orgId,
            @RequestParam(required = false) String status) {
        assertOrgAccess(currentUser, orgId);
        String tenantId = orgScope(currentUser);
        return queryUseCase.findDisputesByFreelancerOrg(orgId, status, tenantId)
                .map(DisputeRestMapper::toSummaryResponse);
    }

    /**
     * GET /disputes/freelancer-org/{orgId}/stats
     * Returns dispute statistics for a FreelancerOrg.
     */
    @GetMapping("/freelancer-org/{orgId}/stats")
    @Operation(summary = "Dispute stats for a FreelancerOrg")
    public Mono<DisputeResponses.DisputeStatsResponse> getDisputeStatsByOrg(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @PathVariable String orgId) {
        assertOrgAccess(currentUser, orgId);
        String tenantId = orgScope(currentUser);
        return queryUseCase.getDisputeStatsByOrg(orgId, tenantId)
                .map(DisputeRestMapper::toStatsResponse);
    }


    /** A filter value that is not one of the enum values is a client error (400), not a server error (LOG-036). */
    private static <E extends Enum<E>> E parseEnum(Class<E> type, String value, String name) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Unknown value for '" + name + "'");
        }
    }

    private static LocalDateTime parseDate(String value, String name) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(value.trim());
        } catch (java.time.format.DateTimeParseException e) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "'" + name + "' must be an ISO local date-time such as 2026-12-25T10:00:00");
        }
    }
}
