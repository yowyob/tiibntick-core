package com.yowyob.tiibntick.core.roles.domain.model;

/**
 * Lifecycle status of a {@link RoleSyncOutboxEntry}.
 *
 * <p>State machine (see {@link RoleSyncOutboxEntry} for the transition methods):
 * <pre>
 *   PENDING ──(picked up by poller)──&gt; PROCESSING ──(Kernel call succeeds)──&gt; PROVISIONED
 *                                          │
 *                                          ├──(Kernel call fails, retries left)──&gt; RETRYING ──(picked up again)──&gt; PROCESSING
 *                                          │
 *                                          └──(Kernel call fails, retries exhausted)──&gt; DEAD
 *
 *   DEAD ──(an operator records that a later entry did the same work)──&gt; SUPERSEDED
 * </pre>
 * {@code FAILED} is a terminal-per-attempt marker reserved for a single failed attempt that
 * is about to be retried in the same transition (see {@link RoleSyncOutboxEntry#asRetrying});
 * it never appears as a row's persisted status on its own — a row is either actively
 * {@code RETRYING} (with a scheduled {@code next_attempt_at}) or has moved to the terminal
 * {@code DEAD} status once retries are exhausted.
 *
 * @author MANFOUO Braun
 */
public enum RoleSyncStatus {
    PENDING,
    PROCESSING,
    PROVISIONED,
    FAILED,
    RETRYING,
    DEAD,

    /**
     * A {@code DEAD} entry whose work was done afterwards by another entry — closed by an
     * operator, never by the application.
     *
     * <p><b>Why this status exists.</b> {@code TntRoleSyncOutboxHealthIndicator} degrades the
     * service as long as one {@code DEAD} row exists, which is right: a dead entry means a side
     * effect the application announced never happened. But nothing could ever clear one. On
     * 7 December 2026 the eleven {@code PROVISION_ROLE} entries that had failed against an
     * obsolete tenant were re-provisioned successfully the same day, and the service still
     * reported {@code DEGRADED} — indefinitely, because the eleven dead rows stayed. The only
     * way out was to delete them by hand in the database, which destroys the very evidence the
     * indicator was built to preserve.
     *
     * <p><b>Why an operator and not the application.</b> Re-provisioning does not reuse the
     * aggregate's id: the eleven replacement rows carried eleven <em>new</em> {@code
     * aggregate_id}s, so not one of them could be matched to the row it replaced. The only link
     * was the role code inside {@code payload}, a {@code text} column with no index — matching
     * on it would scan the table, which is exactly the cost
     * {@link com.yowyob.tiibntick.core.roles.domain.model.RoleSyncOutboxSummary} was created to
     * avoid. Automatic detection would therefore be either wrong or expensive, so closing an
     * entry is a deliberate act that records who decided it and why.
     *
     * <p>Terminal. The row keeps its payload, its attempt count and its original failure in
     * {@code last_error}, prefixed by the closing reason. Nothing is deleted.
     */
    SUPERSEDED
}
