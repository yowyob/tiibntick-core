package com.yowyob.tiibntick.core.roles.adapter.in.web.admin.dto;

import com.yowyob.tiibntick.core.roles.domain.model.RoleSyncOutboxEntry;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * A dead outbox entry as an operator needs to see it, without its {@code payload}.
 *
 * <p>The payload is deliberately left out: it is a JSON snapshot of the aggregate, it carries the
 * whole permission set of a role, and a listing of two hundred of them would be unreadable as
 * well as needlessly wide. What decides whether an entry can be closed is its operation, its
 * aggregate and when it died.
 */
public record RoleSyncOutboxEntryResponse(
        UUID id,
        String operation,
        String aggregateType,
        UUID aggregateId,
        UUID tenantId,
        int attemptCount,
        String lastError,
        LocalDateTime createdAt,
        LocalDateTime processedAt) {

    public static RoleSyncOutboxEntryResponse from(RoleSyncOutboxEntry entry) {
        return new RoleSyncOutboxEntryResponse(
                entry.id(),
                entry.operation() == null ? null : entry.operation().name(),
                entry.aggregateType() == null ? null : entry.aggregateType().name(),
                entry.aggregateId(),
                entry.tenantId(),
                entry.attemptCount(),
                entry.lastError(),
                entry.createdAt(),
                entry.processedAt());
    }
}
