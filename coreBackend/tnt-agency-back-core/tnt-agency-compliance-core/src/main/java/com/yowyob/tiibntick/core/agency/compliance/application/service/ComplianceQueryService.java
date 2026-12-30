package com.yowyob.tiibntick.core.agency.compliance.application.service;

import com.yowyob.tiibntick.common.exception.TntNotFoundException;
import com.yowyob.tiibntick.core.agency.org.application.service.AgencyAccessGuard;
import com.yowyob.tiibntick.core.agency.compliance.application.port.out.DisputeCorePort;
import com.yowyob.tiibntick.core.agency.compliance.application.port.out.IncidentCorePort;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * Read side for compliance: lists and details of disputes and incidents.
 * Ported from the BFF {@code ListComplianceService}.
 */
@Service
public class ComplianceQueryService {

    private final ComplianceOrchestrator orchestrator;
    private final DisputeCorePort disputeCore;
    private final IncidentCorePort incidentCore;
    private final AgencyAccessGuard agencyAccess;

    public ComplianceQueryService(ComplianceOrchestrator orchestrator,
                                  DisputeCorePort disputeCore,
                                  IncidentCorePort incidentCore,
                                  AgencyAccessGuard agencyAccess) {
        this.orchestrator = orchestrator;
        this.disputeCore = disputeCore;
        this.incidentCore = incidentCore;
        this.agencyAccess = agencyAccess;
    }

    public Mono<DisputeCorePort.DisputePage> listDisputes(
            UUID agencyId, UUID tenantId, String status, int page, int size) {
        return listDisputes(agencyId, tenantId, status, null, page, size);
    }

    /** @param q free text searched in the reference and the tracking code; {@code null} for none */
    public Mono<DisputeCorePort.DisputePage> listDisputes(
            UUID agencyId, UUID tenantId, String status, String q, int page, int size) {
        if (!orchestrator.isEnabled()) {
            return Mono.just(new DisputeCorePort.DisputePage(List.of(), page, size, 0));
        }
        return agencyAccess.requireMember(tenantId, agencyId)
                .then(Mono.defer(() -> disputeCore.listDisputes(new DisputeCorePort.ListDisputesRequest(
                        tenantId, agencyId, status, page, size, q))));
    }

    public Flux<IncidentCorePort.IncidentSummary> listIncidents(
            UUID agencyId, UUID tenantId, String status, int page, int size) {
        return listIncidents(agencyId, tenantId, status, null, page, size);
    }

    /** @param q free text searched in the reference, the tracking code and the description; {@code null} for none */
    public Flux<IncidentCorePort.IncidentSummary> listIncidents(
            UUID agencyId, UUID tenantId, String status, String q, int page, int size) {
        if (!orchestrator.isEnabled()) {
            return Flux.empty();
        }
        return agencyAccess.requireMember(tenantId, agencyId)
                .thenMany(Flux.defer(() -> incidentCore.listIncidents(new IncidentCorePort.ListIncidentsRequest(
                        tenantId, agencyId, status, page, size, q))));
    }

    /**
     * One dispute of the agency, found by (tenant, agency, id) (decision D-363, audit LMA-022): the agency of the path is
     * the respondent of the dispute, whatever the id says; another agency's dispute is a 404, as an unknown one.
     */
    public Mono<DisputeCorePort.DisputeDetail> getDispute(UUID tenantId, UUID agencyId, String disputeId) {
        if (!orchestrator.isEnabled()) {
            return Mono.error(new TntNotFoundException(
                    "DISPUTE_NOT_FOUND", "Litige introuvable (compliance désactivé)"));
        }
        return agencyAccess.requireMember(tenantId, agencyId)
                .then(Mono.defer(() -> disputeCore.getDispute(tenantId, disputeId)))
                .filter(d -> agencyId.toString().equalsIgnoreCase(d.respondentId()))
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "DISPUTE_NOT_FOUND", "Dispute not found: " + disputeId)));
    }

    /** One incident of the agency, found by (tenant, agency, id) (decision D-363, audit LMA-022). */
    public Mono<IncidentCorePort.IncidentDetail> getIncident(UUID tenantId, UUID agencyId, UUID incidentId) {
        if (!orchestrator.isEnabled()) {
            return Mono.error(new TntNotFoundException(
                    "INCIDENT_NOT_FOUND", "Incident introuvable (compliance désactivé)"));
        }
        return agencyAccess.requireMember(tenantId, agencyId)
                .then(Mono.defer(() -> incidentCore.getIncident(tenantId, incidentId)))
                .filter(i -> agencyId.equals(i.agencyId()))
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "INCIDENT_NOT_FOUND", "Incident not found: " + incidentId)));
    }
}
