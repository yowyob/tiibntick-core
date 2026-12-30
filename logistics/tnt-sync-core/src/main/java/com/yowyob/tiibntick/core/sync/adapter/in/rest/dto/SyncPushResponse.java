package com.yowyob.tiibntick.core.sync.adapter.in.rest.dto;

import java.util.List;

public record SyncPushResponse(
        String sessionId,
        int operationsSubmitted,
        int operationsApplied,
        int conflictsDetected,
        int conflictsResolved,
        int discarded,
        List<ConflictDto> conflicts,
        String newSyncToken,
        String message,
        List<RejectedDto> rejected
) {
    public SyncPushResponse(String sessionId, int operationsSubmitted, int operationsApplied, int conflictsDetected,
                            int conflictsResolved, int discarded, List<ConflictDto> conflicts, String newSyncToken,
                            String message) {
        this(sessionId, operationsSubmitted, operationsApplied, conflictsDetected, conflictsResolved, discarded,
                conflicts, newSyncToken, message, List.of());
    }

    /**
     * An operation the server refused on purpose (missing permission, someone else's resource): not applied, not a
     * conflict, never retried. The device undoes its optimistic change and shows {@code reason}.
     */
    public record RejectedDto(
            String operationId,
            String aggregateType,
            String aggregateId,
            String code,
            String reason,
            java.util.Map<String, String> details
    ) {
        public RejectedDto(String operationId, String aggregateType, String aggregateId, String code, String reason) {
            this(operationId, aggregateType, aggregateId, code, reason, java.util.Map.of());
        }
    }

    public record ConflictDto(
            String aggregateType,
            String aggregateId,
            String resolution,
            String resolvedValue
    ) {}
}
