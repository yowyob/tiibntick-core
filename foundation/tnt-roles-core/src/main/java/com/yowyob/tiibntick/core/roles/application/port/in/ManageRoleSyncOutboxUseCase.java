package com.yowyob.tiibntick.core.roles.application.port.in;

import com.yowyob.tiibntick.core.roles.domain.model.RoleSyncOutboxEntry;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.UUID;

/**
 * Lets an operator look at the dead Kernel role-sync entries and close the ones a later entry
 * has already dealt with.
 *
 * <p>Exists because {@code TntRoleSyncOutboxHealthIndicator} degrades the service as long as one
 * {@code DEAD} row remains — which is the point — while nothing could ever clear one. On
 * 7 December 2026 eleven entries that had failed against an obsolete tenant were re-provisioned
 * the same day and the service still reported {@code DEGRADED}, with deleting the rows in the
 * database as the only way out. That destroys the evidence the indicator exists to keep.
 *
 * <p>Closing is deliberate rather than automatic: re-provisioning does not reuse the aggregate's
 * id, so a replacement row cannot be matched to the row it replaces except through the role code
 * inside the unindexed {@code payload} column. Guessing would be either wrong or as expensive as
 * the scan this module was redesigned to avoid.
 */
public interface ManageRoleSyncOutboxUseCase {

    /**
     * The oldest dead entries, bounded.
     *
     * @param maxRows hard upper bound, at least 1
     * @return the oldest dead entries first
     */
    Flux<RoleSyncOutboxEntry> listDeadEntries(int maxRows);

    /**
     * Closes the designated dead entries, keeping every row and its original failure.
     *
     * <p>An entry that is no longer dead is skipped rather than refused: a concurrent retry may
     * have revived it between the listing and the call. The count says what actually changed.
     *
     * @param ids    the entries to close
     * @param reason why they no longer matter — recorded on the rows, not only logged
     * @return the number of entries actually closed
     */
    Mono<Long> closeSupersededEntries(Collection<UUID> ids, String reason);
}
