package com.yowyob.tiibntick.core.roles.domain.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * A transactional-outbox entry queuing a local RBAC write ({@link Role} or
 * {@link UserRoleAssignment}) for eventual sync to the Kernel over HTTP.
 *
 * <p>Local RBAC persistence (Chantier D · Audit n°6 · S5) lets {@code tnt-roles-core}
 * accept role/assignment writes without a synchronous, in-request round-trip to the
 * Kernel. Each write appends a {@code RoleSyncOutboxEntry} in the same local transaction;
 * a poller (built in a later phase, mirroring {@code yow-event-kernel}'s
 * {@code OutboxPollerService}) drains {@code PENDING}/{@code RETRYING} rows and replays
 * them against the Kernel's HTTP role/assignment endpoints.
 *
 * <p><b>State machine:</b>
 * <pre>
 *                 ┌────────────────────────────────────────────────────────┐
 *                 │                                                        │
 *                 ▼                                                        │
 *   PENDING ──asProcessing()──&gt; PROCESSING ──asProvisioned()──&gt; PROVISIONED (terminal)
 *                                    │
 *                                    ├──asRetrying()──&gt; RETRYING ──asProcessing()──┘
 *                                    │
 *                                    └──asDead()──&gt; DEAD (terminal)
 * </pre>
 * <ul>
 *   <li>{@link #pending} creates a new entry in {@link RoleSyncStatus#PENDING}, ready for
 *       the poller to pick up.</li>
 *   <li>{@link #asProcessing()} — the poller claimed the entry (typically via
 *       {@code SELECT ... FOR UPDATE SKIP LOCKED}); the attempt counter is incremented so
 *       repeated failures can be counted even if the process crashes mid-attempt.</li>
 *   <li>{@link #asProvisioned(UUID)} — the Kernel call succeeded; the returned Kernel-side
 *       identifier is recorded and {@code processedAt} is stamped. Terminal state.</li>
 *   <li>{@link #asRetrying(String, LocalDateTime)} — the Kernel call failed but retries
 *       remain; the error is recorded and the entry is rescheduled for
 *       {@code nextAttemptAt}, to be picked up by the poller again.</li>
 *   <li>{@link #asDead(String)} — the Kernel call failed and retries are exhausted (a
 *       decision made by the poller, not by this type); the entry stops being polled and
 *       is left for manual/ops inspection. Terminal state.</li>
 * </ul>
 *
 * <p>Deliberately not a JPA/R2DBC entity — this is a pure domain value object, mapped
 * to/from {@code RoleSyncOutboxEntity} by the persistence adapter, matching the style of
 * {@link Role} and {@link UserRoleAssignment} in this package.
 *
 * @author MANFOUO Braun
 */
public record RoleSyncOutboxEntry(
        UUID id,
        RoleSyncOperation operation,
        RoleSyncAggregateType aggregateType,
        UUID aggregateId,
        UUID tenantId,
        String payload,
        RoleSyncStatus status,
        int attemptCount,
        String lastError,
        UUID kernelRefId,
        LocalDateTime createdAt,
        LocalDateTime nextAttemptAt,
        LocalDateTime processedAt
) {

    /**
     * Creates a new outbox entry in {@link RoleSyncStatus#PENDING}, ready for the poller
     * to pick up immediately ({@code nextAttemptAt} = now).
     *
     * @param operation     the Kernel-facing operation this entry drives
     * @param aggregateType whether {@code aggregateId} refers to a {@link Role} or a
     *                      {@link UserRoleAssignment}
     * @param aggregateId   the local aggregate's id
     * @param tenantId      tenant the write belongs to
     * @param payload       JSON snapshot of the aggregate, parsed by the poller/worker
     * @return a new PENDING entry with a fresh id, zero attempts, and no error/kernel ref
     */
    public static RoleSyncOutboxEntry pending(RoleSyncOperation operation, RoleSyncAggregateType aggregateType,
            UUID aggregateId, UUID tenantId, String payload) {
        LocalDateTime now = LocalDateTime.now();
        return new RoleSyncOutboxEntry(
                UUID.randomUUID(),
                operation,
                aggregateType,
                aggregateId,
                tenantId,
                payload,
                RoleSyncStatus.PENDING,
                0,
                null,
                null,
                now,
                now,
                null
        );
    }

    /**
     * Transitions to {@link RoleSyncStatus#PROCESSING} and increments the attempt counter.
     * Called by the poller right after claiming this row.
     *
     * <p><strong>{@code nextAttemptAt} is stamped to now: for a PROCESSING row it means
     * "claimed at".</strong> Without it, a claim leaves no trace of when it happened, and a
     * process that stops mid-attempt — a restart, an OOM kill, a lost pod — leaves the row in
     * PROCESSING with no way to tell a claim made one second ago from one made in September.
     * Since {@code RoleSyncOutboxRepository#fetchPendingBatch(int)} only ever returns PENDING
     * and RETRYING rows, such a row had no recovery path at all: 274 of them were counted on
     * 27 November 2026, the oldest from before the Kernel outage, none of which would ever
     * have been retried. {@code RoleSyncOutboxRepository#requeueStaleClaims(Duration)} uses
     * this stamp to find them.
     *
     * <p>Safe to reuse the field: it is only read for PENDING and RETRYING rows, and both
     * {@link #asRetrying(String, LocalDateTime)} and {@link #asDeferred(String, LocalDateTime)}
     * overwrite it when the row goes back into the queue.
     *
     * @return a copy with {@code status=PROCESSING}, {@code attemptCount+1}, and
     *         {@code nextAttemptAt} marking the claim
     */
    public RoleSyncOutboxEntry asProcessing() {
        return new RoleSyncOutboxEntry(
                id, operation, aggregateType, aggregateId, tenantId, payload,
                RoleSyncStatus.PROCESSING, attemptCount + 1, lastError, kernelRefId,
                createdAt, LocalDateTime.now(), processedAt
        );
    }

    /**
     * Transitions to the terminal {@link RoleSyncStatus#PROVISIONED} state after a
     * successful Kernel call.
     *
     * @param kernelRefId the Kernel-side id returned for this role/assignment
     * @return a copy with {@code status=PROVISIONED}, {@code lastError=null},
     *         {@code kernelRefId} set, and {@code processedAt} stamped to now
     */
    public RoleSyncOutboxEntry asProvisioned(UUID kernelRefId) {
        return new RoleSyncOutboxEntry(
                id, operation, aggregateType, aggregateId, tenantId, payload,
                RoleSyncStatus.PROVISIONED, attemptCount, null, kernelRefId,
                createdAt, nextAttemptAt, LocalDateTime.now()
        );
    }

    /**
     * Transitions to {@link RoleSyncStatus#RETRYING} after a failed Kernel call, when
     * retries remain. Records the error and reschedules the next attempt.
     *
     * @param error         the failure detail, retained for observability/debugging
     * @param nextAttemptAt when the poller should retry this entry
     * @return a copy with {@code status=RETRYING}, {@code lastError} set, and
     *         {@code nextAttemptAt} updated
     */
    public RoleSyncOutboxEntry asRetrying(String error, LocalDateTime nextAttemptAt) {
        return new RoleSyncOutboxEntry(
                id, operation, aggregateType, aggregateId, tenantId, payload,
                RoleSyncStatus.RETRYING, attemptCount, error, kernelRefId,
                createdAt, nextAttemptAt, processedAt
        );
    }

    /**
     * Reschedules the entry <strong>without consuming a retry attempt</strong> — for a
     * failure in which the Kernel was never actually called, i.e. an open or half-open
     * circuit breaker refusing the call outright.
     *
     * <p>{@link #asProcessing()} increments {@code attemptCount} <em>before</em> the attempt
     * is made, so a call that never left the process would otherwise burn one of the ten
     * attempts that lead to {@link RoleSyncStatus#DEAD DEAD}. That is how, on 26 November
     * 2026, an unreachable Kernel destroyed several thousand entries in a few hours instead
     * of leaving them queued: the breaker rejected 50 claimed rows per cycle, and ten
     * rejections were enough to kill a row that had never been tried once. The increment is
     * therefore rolled back here. An unreachable Kernel must make the queue <em>wait</em>,
     * never make it shrink.
     *
     * @param reason        why the call was refused (recorded as {@code lastError} for ops)
     * @param nextAttemptAt when the poller may claim this entry again
     * @return a copy with {@code status=RETRYING}, {@code attemptCount} restored to its
     *         pre-attempt value (floored at zero), and {@code nextAttemptAt} rescheduled
     */
    public RoleSyncOutboxEntry asDeferred(String reason, LocalDateTime nextAttemptAt) {
        return new RoleSyncOutboxEntry(
                id, operation, aggregateType, aggregateId, tenantId, payload,
                RoleSyncStatus.RETRYING, Math.max(0, attemptCount - 1), reason, kernelRefId,
                createdAt, nextAttemptAt, processedAt
        );
    }

    /**
     * Transitions to the terminal {@link RoleSyncStatus#DEAD} state once the poller has
     * exhausted the configured retry budget for this entry.
     *
     * @param error the final failure detail
     * @return a copy with {@code status=DEAD}, {@code lastError} set, and
     *         {@code processedAt} stamped to now
     */
    public RoleSyncOutboxEntry asDead(String error) {
        return new RoleSyncOutboxEntry(
                id, operation, aggregateType, aggregateId, tenantId, payload,
                RoleSyncStatus.DEAD, attemptCount, error, kernelRefId,
                createdAt, nextAttemptAt, LocalDateTime.now()
        );
    }

    /**
     * Closes a {@link RoleSyncStatus#DEAD DEAD} entry whose work a later entry has done,
     * without deleting anything.
     *
     * <p>Only a {@code DEAD} entry can be closed this way. Allowing it on a live entry would
     * silence an operation still in flight, which is the opposite of the point.
     *
     * <p>The original failure is kept: {@code lastError} becomes the reason followed by the
     * error it replaces, so the row still says why it died and why it was closed.
     *
     * @param reason why this entry no longer matters — who decided, and on what grounds
     * @return a copy with {@code status=SUPERSEDED} and {@code processedAt} stamped to now
     * @throws IllegalStateException    if this entry is not {@code DEAD}
     * @throws IllegalArgumentException if {@code reason} is null or blank
     */
    public RoleSyncOutboxEntry asSuperseded(String reason) {
        if (status != RoleSyncStatus.DEAD) {
            throw new IllegalStateException(
                    "Only a DEAD entry can be superseded; entry " + id + " is " + status);
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A closing reason is required to supersede entry " + id);
        }
        String trace = lastError == null || lastError.isBlank()
                ? reason.trim()
                : reason.trim() + " | previously: " + lastError;
        return new RoleSyncOutboxEntry(
                id, operation, aggregateType, aggregateId, tenantId, payload,
                RoleSyncStatus.SUPERSEDED, attemptCount, trace, kernelRefId,
                createdAt, nextAttemptAt, LocalDateTime.now()
        );
    }
}
