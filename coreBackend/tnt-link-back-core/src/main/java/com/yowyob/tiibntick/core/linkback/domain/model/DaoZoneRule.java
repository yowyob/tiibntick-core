package com.yowyob.tiibntick.core.linkback.domain.model;

import java.time.Instant;
import java.util.UUID;

/** A rule a zone voted for: it came from one approved proposal and stays until an administrator lifts it. */
public record DaoZoneRule(UUID id, UUID tenantId, UUID zoneId, UUID proposalId, DaoRuleType type, String value,
                          boolean active, Instant createdAt) {

    public static DaoZoneRule fromApproved(DaoProposal proposal) {
        return new DaoZoneRule(UUID.randomUUID(), proposal.getTenantId(), proposal.getZoneId(), proposal.getId(),
                proposal.getRuleType(), proposal.getRuleValue(), true, Instant.now());
    }
}
