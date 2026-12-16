package com.yowyob.tiibntick.core.incident.adapter.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.incident.adapter.web.dto.*;
import com.yowyob.tiibntick.core.incident.adapter.web.mapper.IncidentWebMapper;
import com.yowyob.tiibntick.core.incident.application.command.*;
import com.yowyob.tiibntick.core.incident.application.query.IncidentRequesterContext;
import com.yowyob.tiibntick.core.incident.application.query.ListIncidentsQuery;
import com.yowyob.tiibntick.core.incident.domain.enums.IncidentStatus;
import com.yowyob.tiibntick.core.incident.port.inbound.*;
import com.yowyob.tiibntick.core.roles.domain.exception.TntRoleException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * REST controller exposing the main incident management API under /api/v1/incidents.
 *
 * <p>Part of the tnt-incident-core module - TiiBnTick Logistics Layer.
 *
 * @author MANFOUO Braun
 * @version 0.0.1
 * @since TiiBnTick Core 0.0.1
 */

@RestController
@RequestMapping("/api/v1/incidents")
@RequiredArgsConstructor
public class IncidentController {

    private final IReportIncidentUseCase reportIncidentUseCase;
    private final IReportDriverWithdrawalUseCase reportDriverWithdrawalUseCase;
    private final ITriageIncidentUseCase triageIncidentUseCase;
    private final IStartAutoResolutionUseCase startAutoResolutionUseCase;
    private final IResolveIncidentUseCase resolveIncidentUseCase;
    private final ICloseIncidentUseCase closeIncidentUseCase;
    private final ICancelIncidentUseCase cancelIncidentUseCase;
    private final IEscalateIncidentUseCase escalateIncidentUseCase;
    private final IAttachEvidenceUseCase attachEvidenceUseCase;
    private final IQueryIncidentUseCase queryIncidentUseCase;
    private final com.yowyob.tiibntick.core.incident.port.inbound.IResolutionConfirmationUseCase resolutionConfirmationUseCase;
    private final IncidentWebMapper webMapper;

    /**
     * True when the caller holds {@code incident:manage} — sees/acts on every incident in
     * their tenant. Non-privileged callers are restricted to incidents they reported.
     */
    private boolean isPrivileged(TntUserIdentity identity) {
        return identity.hasPermission("incident", "manage");
    }

    private IncidentRequesterContext contextOf(TntUserIdentity identity) {
        return IncidentAccess.contextOf(identity);
    }

    /** Non-privileged callers may only act as themselves — reject impersonation attempts. */
    private void assertActingAsSelf(TntUserIdentity identity, UUID actorIdInPayload) {
        if (!isPrivileged(identity) && (actorIdInPayload == null || !actorIdInPayload.equals(identity.actorId()))) {
            throw TntRoleException.forbidden("incident", "create");
        }
    }


    /**
     * Reports a new delivery incident.
     *
     * @param req the incident report payload
     * @return HTTP 201 with the created incident
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<IncidentResponse> reportIncident(@CurrentUser TntUserIdentity identity,
                                                  @Valid @RequestBody ReportIncidentRequest req) {
        assertActingAsSelf(identity, req.getReportedByActorId());
        return reportIncidentUseCase.execute(
                ReportIncidentCommand.builder()
                        .tenantId(identity.tenantId()).agencyId(req.getAgencyId())
                        .missionId(req.getMissionId()).platform(req.getPlatform())
                        .type(req.getType()).description(req.getDescription())
                        .reportedByActorId(req.getReportedByActorId())
                        .reportedByRole(req.getReportedByRole())
                        .affectedParcelIds(req.getAffectedParcelIds())
                        .currentLat(req.getCurrentLat()).currentLng(req.getCurrentLng())
                        .blockingForced(req.isBlockingForced())
                        .build()
        ).map(webMapper::toResponse);
    }

    /**
     * Lot L3: the incident types a courier may declare (QO-12), in declaration order, for the declaration form.
     */
    @GetMapping("/declarable-types")
    public reactor.core.publisher.Flux<com.yowyob.tiibntick.core.incident.domain.enums.IncidentType> declarableTypes() {
        return reactor.core.publisher.Flux.fromIterable(
                com.yowyob.tiibntick.core.incident.domain.enums.IncidentType.declarableByCourier());
    }

    /**
     * Reports a driver withdrawal as an incident.
     *
     * @param req the withdrawal payload
     * @return HTTP 201 with the created incident
     */
    @PostMapping("/driver-withdrawal")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<IncidentResponse> reportWithdrawal(@CurrentUser TntUserIdentity identity,
                                                    @Valid @RequestBody ReportIncidentRequest req) {
        assertActingAsSelf(identity, req.getReportedByActorId());
        return reportDriverWithdrawalUseCase.execute(
                ReportDriverWithdrawalCommand.builder()
                        .tenantId(identity.tenantId()).agencyId(req.getAgencyId())
                        .missionId(req.getMissionId()).platform(req.getPlatform())
                        .driverActorId(req.getReportedByActorId())
                        .driverRole(req.getReportedByRole())
                        .withdrawalType(req.getType()).justification(req.getDescription())
                        .affectedParcelIds(req.getAffectedParcelIds())
                        .currentLat(req.getCurrentLat()).currentLng(req.getCurrentLng())
                        .build()
        ).map(webMapper::toResponse);
    }

    /**
     * Retrieves an incident by its UUID.
     *
     * @param id the incident UUID
     * @return the incident response
     */
    @GetMapping("/{id}")
    public Mono<IncidentResponse> getById(@CurrentUser TntUserIdentity identity, @PathVariable UUID id) {
        return queryIncidentUseCase.getById(id, contextOf(identity)).map(webMapper::toResponse);
    }

    /**
     * Retrieves an incident by its human-readable reference code.
     *
     * @param referenceCode the reference code (e.g. TNT-INC-042381)
     * @return the incident response
     */
    @GetMapping("/ref/{referenceCode}")
    public Mono<IncidentResponse> getByRef(@CurrentUser TntUserIdentity identity, @PathVariable String referenceCode) {
        return queryIncidentUseCase.getByReferenceCode(referenceCode, contextOf(identity)).map(webMapper::toResponse);
    }

    /**
     * Lists incidents for an agency with optional status filter. {@code agencyId} is optional —
     * GO/FREELANCER-platform callers have none; omitting it lists the caller's own reported
     * incidents instead (requires {@code incident:manage} to omit it and still see more than one's
     * own incidents, enforced in {@link com.yowyob.tiibntick.core.incident.application.service.IncidentQueryService}).
     *
     * @param agencyId the agency UUID, or null for a GO/FREELANCER-platform "my incidents" query
     * @param tenantId the tenant UUID
     * @param status   optional status filter
     * @param page     zero-based page index
     * @param size     page size
     * @return stream of incident responses
     */
    @GetMapping
    public Flux<IncidentResponse> listByAgency(
            @CurrentUser TntUserIdentity identity,
            @RequestParam(required = false) UUID agencyId,
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) IncidentStatus status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        if (tenantId != null && !tenantId.equals(identity.tenantId()) && !IncidentAccess.isPlatformAdmin(identity)) {
            return Flux.error(TntRoleException.forbidden("incident", "read"));
        }
        // A tenant's manager lists within their tenant; a participant (no tenant asked) lists the incidents they
        // reported, in whatever tenant they were recorded.
        UUID scope = tenantId != null ? tenantId : (isPrivileged(identity) ? identity.tenantId() : null);
        return queryIncidentUseCase.listByAgency(
                ListIncidentsQuery.builder()
                        .agencyId(agencyId).tenantId(scope)
                        .status(status).page(page).size(size)
                        .requesterActorId(identity.actorId())
                        .privileged(isPrivileged(identity))
                        .build()
        ).filter(i -> matches(q, i.getReferenceCode(), i.getTrackingCode(), i.getDescription()))
                .map(webMapper::toResponse);
    }

    /**
     * Case-insensitive substring search ({@code q}) on the reference, the tracking code and the description; no text
     * keeps everything.
     */
    static boolean matches(String q, String... texts) {
        if (q == null || q.isBlank()) {
            return true;
        }
        String needle = q.trim().toLowerCase(java.util.Locale.ROOT);
        for (String t : texts) {
            if (t != null && t.toLowerCase(java.util.Locale.ROOT).contains(needle)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Triggers the triage phase for an incident.
     *
     * @param id  the incident UUID
     * @param req triage parameters
     * @return the triaged incident
     */
    @PostMapping("/{id}/triage")
    public Mono<IncidentResponse> triage(@CurrentUser TntUserIdentity identity,
                                          @PathVariable UUID id,
                                          @Valid @RequestBody TriageRequest req) {
        IncidentAccess.requireManage(identity);
        return queryIncidentUseCase.getById(id, contextOf(identity))
                .flatMap(existing -> triageIncidentUseCase.execute(
                        TriageIncidentCommand.builder()
                                .incidentId(id)
                                .triggeredByActorId(req.getTriggeredByActorId())
                                .driverReputationScore(req.getDriverReputationScore())
                                .parcelValueNormalized(req.getParcelValueNormalized())
                                .zoneDangerIndex(req.getZoneDangerIndex())
                                .cargoSensitivity(req.getCargoSensitivity())
                                .weatherIndex(req.getWeatherIndex())
                                .driverIncidentHistory(req.getDriverIncidentHistory())
                                .missionComplexity(req.getMissionComplexity())
                                .slaDeadlineEpochSeconds(req.getSlaDeadlineEpochSeconds())
                                .build()
                ))
                .map(webMapper::toResponse);
    }

    /**
     * Starts the automatic resolution engine for an incident.
     *
     * @param id the incident UUID
     * @return the incident in AUTO_RESOLVING state
     */
    @PostMapping("/{id}/auto-resolve")
    public Mono<IncidentResponse> startAutoResolution(@CurrentUser TntUserIdentity identity, @PathVariable UUID id) {
        IncidentAccess.requireManage(identity);
        return queryIncidentUseCase.getById(id, contextOf(identity))
                .flatMap(existing -> startAutoResolutionUseCase.execute(id))
                .map(webMapper::toResponse);
    }

    /**
     * Escalates an incident.
     *
     * @param id  the incident UUID
     * @param req escalation parameters
     * @return the escalated incident
     */
    @PostMapping("/{id}/escalate")
    public Mono<IncidentResponse> escalate(@CurrentUser TntUserIdentity identity,
                                            @PathVariable UUID id,
                                            @Valid @RequestBody EscalateRequest req) {
        IncidentAccess.requireSelfUnlessManager(identity, req.getEscalatedByActorId());
        return queryIncidentUseCase.getById(id, contextOf(identity))
                .flatMap(existing -> escalateIncidentUseCase.execute(
                        EscalateIncidentCommand.builder()
                                .incidentId(id)
                                .escalatedByActorId(req.getEscalatedByActorId())
                                .escalatedByRole(req.getEscalatedByRole())
                                .targetActorId(req.getTargetActorId())
                                .targetRole(req.getTargetRole())
                                .reason(req.getReason())
                                .triggerDispute(req.isTriggerDispute())
                                .fraudEvidence(req.getFraudEvidence())
                                .build()
                ))
                .map(webMapper::toResponse);
    }

    /**
     * Marks an incident as resolved.
     *
     * @param id  the incident UUID
     * @param req resolution parameters
     * @return the resolved incident
     */
    @PostMapping("/{id}/resolve")
    public Mono<IncidentResponse> resolve(@CurrentUser TntUserIdentity identity,
                                           @PathVariable UUID id,
                                           @Valid @RequestBody ResolveRequest req) {
        if (!isPrivileged(identity)) {
            // I6: the declaring courier closes his own non-blocking incident
            IncidentAccess.requireSelfUnlessManager(identity, req.getResolvedByActorId());
            IncidentAccess.requireCreate(identity);
            return resolutionConfirmationUseCase.resolveOwnNonBlocking(id, identity.actorId(), req.getResolutionNotes())
                    .map(webMapper::toResponse);
        }
        if (req.getResolutionMode() == null) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "resolutionMode is required");
        }
        return queryIncidentUseCase.getById(id, contextOf(identity))
                .flatMap(existing -> resolveIncidentUseCase.execute(
                        ResolveIncidentCommand.builder()
                                .incidentId(id)
                                .resolvedByActorId(req.getResolvedByActorId())
                                .resolutionMode(req.getResolutionMode())
                                .resolutionNotes(req.getResolutionNotes())
                                .deliveryOutcome(req.getDeliveryOutcome())
                                .responsibleParty(req.getResponsibleParty())
                                .build()
                ))
                .map(webMapper::toResponse);
    }

    /** I23 (QO-14): the manager proposes a resolution; the declaring courier confirms or contests it. */
    @PostMapping("/{id}/propose-resolution")
    public Mono<IncidentResponse> proposeResolution(@CurrentUser TntUserIdentity identity, @PathVariable UUID id,
                                                    @Valid @RequestBody ProposeResolutionRequest req) {
        IncidentAccess.requireManage(identity);
        return queryIncidentUseCase.getById(id, contextOf(identity))
                .flatMap(existing -> resolutionConfirmationUseCase.propose(id, identity.actorId(),
                        req.getDeliveryOutcome(), req.getResponsibleParty(), req.getNote()))
                .map(webMapper::toResponse);
    }

    /** I24: the declaring courier confirms the proposed resolution. */
    @PostMapping("/{id}/confirm-resolution")
    public Mono<IncidentResponse> confirmResolution(@CurrentUser TntUserIdentity identity, @PathVariable UUID id) {
        IncidentAccess.requireCreate(identity);
        return resolutionConfirmationUseCase.confirm(id, identity.actorId()).map(webMapper::toResponse);
    }

    /** I25: the declaring courier contests the proposed resolution; back to the manager. */
    @PostMapping("/{id}/contest-resolution")
    public Mono<IncidentResponse> contestResolution(@CurrentUser TntUserIdentity identity, @PathVariable UUID id,
                                                    @RequestParam String reason) {
        IncidentAccess.requireCreate(identity);
        return resolutionConfirmationUseCase.contest(id, identity.actorId(), reason).map(webMapper::toResponse);
    }

    /**
     * Closes a resolved incident.
     *
     * @param id              the incident UUID
     * @param closedByActorId the actor performing the closure
     * @return the closed incident
     */
    @PostMapping("/{id}/close")
    public Mono<IncidentResponse> close(@CurrentUser TntUserIdentity identity,
                                         @PathVariable UUID id,
                                         @RequestParam UUID closedByActorId) {
        IncidentAccess.requireManage(identity);
        return queryIncidentUseCase.getById(id, contextOf(identity))
                .flatMap(existing -> closeIncidentUseCase.execute(id, closedByActorId))
                .map(webMapper::toResponse);
    }

    /**
     * Cancels an incident.
     *
     * @param id                 the incident UUID
     * @param cancelledByActorId the actor performing the cancellation
     * @param reason             cancellation reason
     * @return the cancelled incident
     */
    @PostMapping("/{id}/cancel")
    public Mono<IncidentResponse> cancel(@CurrentUser TntUserIdentity identity,
                                          @PathVariable UUID id,
                                          @RequestParam UUID cancelledByActorId,
                                          @RequestParam String reason) {
        IncidentAccess.requireSelfUnlessManager(identity, cancelledByActorId);
        return queryIncidentUseCase.getById(id, contextOf(identity))
                .flatMap(existing -> {
                    // I31: the courier cancels only while REPORTED / ACKNOWLEDGED / TRIAGED, the manager afterwards
                    if (!isPrivileged(identity) && existing.getStatus() != IncidentStatus.REPORTED
                            && existing.getStatus() != IncidentStatus.ACKNOWLEDGED
                            && existing.getStatus() != IncidentStatus.TRIAGED) {
                        return Mono.error(new org.springframework.web.server.ResponseStatusException(
                                HttpStatus.CONFLICT, "Incident " + existing.getStatus()
                                + " can only be cancelled by its manager"));
                    }
                    return cancelIncidentUseCase.execute(id, cancelledByActorId, reason);
                })
                .map(webMapper::toResponse);
    }

    /**
     * Attaches a digital evidence file to an incident.
     *
     * @param id  the incident UUID
     * @param req evidence details
     */
    @PostMapping("/{id}/evidence")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Void> attachEvidence(@CurrentUser TntUserIdentity identity,
                                      @PathVariable UUID id,
                                      @Valid @RequestBody AttachEvidenceRequest req) {
        assertActingAsSelf(identity, req.getCapturedByActorId());
        return queryIncidentUseCase.getById(id, contextOf(identity))
                .flatMap(existing -> attachEvidenceUseCase.execute(
                        AttachEvidenceCommand.builder()
                                .incidentId(id)
                                .evidenceType(req.getEvidenceType())
                                .fileUrl(req.getFileUrl())
                                .mimeType(req.getMimeType())
                                .capturedByActorId(req.getCapturedByActorId())
                                .capturedByRole(req.getCapturedByRole())
                                .sha256Checksum(req.getSha256Checksum())
                                .latitude(req.getLatitude())
                                .longitude(req.getLongitude())
                                .build()
                ))
                .then();
    }

    /**
     * Returns the ordered event timeline for an incident.
     *
     * @param id the incident UUID
     * @return ordered stream of event log entries
     */
    @GetMapping("/{id}/timeline")
    public Flux<IncidentTimelineEntryResponse> getTimeline(@CurrentUser TntUserIdentity identity, @PathVariable UUID id) {
        return queryIncidentUseCase.getTimeline(id, contextOf(identity)).map(webMapper::toTimelineResponse);
    }

    /**
     * Returns the blockchain chain blocks for a multi-parcel incident.
     *
     * @param id the incident UUID
     * @return ordered stream of blockchain records
     */
    @GetMapping("/{id}/blockchain")
    public Flux<IncidentBlockchainRecordResponse> getBlockchainChain(@CurrentUser TntUserIdentity identity, @PathVariable UUID id) {
        return queryIncidentUseCase.getBlockchainChain(id, contextOf(identity)).map(webMapper::toBlockchainResponse);
    }

    /**
     * Returns incident KPI metrics for an agency.
     *
     * @param agencyId the agency UUID
     * @param tenantId the tenant UUID
     * @return the KPI snapshot
     */
    @GetMapping("/kpi")
    public Mono<AgencyIncidentKpiResponse> getKpi(@CurrentUser TntUserIdentity identity,
                                                   @RequestParam UUID agencyId, @RequestParam UUID tenantId) {
        IncidentAccess.requireManage(identity);
        return queryIncidentUseCase.getAgencyKpi(agencyId, tenantId, contextOf(identity)).map(webMapper::toKpiResponse);
    }
}
