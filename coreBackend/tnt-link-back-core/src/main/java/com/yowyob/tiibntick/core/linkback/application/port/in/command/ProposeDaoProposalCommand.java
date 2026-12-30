package com.yowyob.tiibntick.core.linkback.application.port.in.command;

import java.time.Instant;
import java.util.UUID;

public record ProposeDaoProposalCommand(
        UUID zoneId,
        UUID tenantId,
        String title,
        String description,
        UUID proposerId,
        Instant votingDeadline,
        com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleType ruleType,
        String ruleValue
) {
    public ProposeDaoProposalCommand(UUID zoneId, UUID tenantId, String title, String description, UUID proposerId,
                                     Instant votingDeadline) {
        this(zoneId, tenantId, title, description, proposerId, votingDeadline, null, null);
    }
}
