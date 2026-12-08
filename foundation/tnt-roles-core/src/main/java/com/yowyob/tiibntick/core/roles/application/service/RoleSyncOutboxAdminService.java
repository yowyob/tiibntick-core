package com.yowyob.tiibntick.core.roles.application.service;

import com.yowyob.tiibntick.core.roles.application.port.in.ManageRoleSyncOutboxUseCase;
import com.yowyob.tiibntick.core.roles.application.port.out.RoleSyncOutboxRepository;
import com.yowyob.tiibntick.core.roles.domain.model.RoleSyncOutboxEntry;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.UUID;

/**
 * Serves {@link ManageRoleSyncOutboxUseCase} on top of {@link RoleSyncOutboxRepository}.
 *
 * <p>Thin on purpose: the closing rule itself lives in the domain
 * ({@code RoleSyncOutboxEntry#asSuperseded}) and in the {@code AND status = 'DEAD'} of the
 * update, so a stale list of ids cannot silence an entry that is still in flight.
 *
 * <p>Every closure is logged at {@code WARN} with its count and reason. Losing the evidence of
 * these failures is precisely what this feature is meant to prevent, so the act of declaring
 * them irrelevant is itself worth a line in the journal.
 */
@Slf4j
public class RoleSyncOutboxAdminService implements ManageRoleSyncOutboxUseCase {

    /** Beyond this, a listing stops being something an operator reads and starts being a dump. */
    static final int MAX_ROWS = 200;

    private final RoleSyncOutboxRepository outboxRepository;

    public RoleSyncOutboxAdminService(RoleSyncOutboxRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    @Override
    public Flux<RoleSyncOutboxEntry> listDeadEntries(int maxRows) {
        if (maxRows < 1) {
            return Flux.error(new IllegalArgumentException("maxRows must be at least 1, got " + maxRows));
        }
        return outboxRepository.findDeadPage(Math.min(maxRows, MAX_ROWS));
    }

    @Override
    public Mono<Long> closeSupersededEntries(Collection<UUID> ids, String reason) {
        if (ids == null || ids.isEmpty()) {
            return Mono.just(0L);
        }
        if (reason == null || reason.isBlank()) {
            return Mono.error(new IllegalArgumentException("A closing reason is required"));
        }
        return outboxRepository.supersedeDead(ids, reason)
                .doOnNext(closed -> {
                    if (closed < ids.size()) {
                        log.warn("Role-sync outbox: {} of {} entries closed as SUPERSEDED (reason: {}). "
                                        + "The others were no longer DEAD.", closed, ids.size(), reason);
                    } else {
                        log.warn("Role-sync outbox: {} entries closed as SUPERSEDED (reason: {}).", closed, reason);
                    }
                });
    }
}
