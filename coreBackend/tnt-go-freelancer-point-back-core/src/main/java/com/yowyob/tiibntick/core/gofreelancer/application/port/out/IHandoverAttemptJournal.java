package com.yowyob.tiibntick.core.gofreelancer.application.port.out;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.HandoverStep;
import java.time.Instant;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Append-only journal of every handover code check (D-318): who, when, which step, what came out. It never holds the
 * code that was typed nor the one that was expected. The database refuses any update or delete of a row.
 */
public interface IHandoverAttemptJournal {

    /** What a check ended in. */
    enum Outcome {
        /** The code was right. */
        OK,
        /** The code was wrong (counted against the step). */
        WRONG_CODE,
        /** The step was blocked: the check was refused whatever the code. */
        BLOCKED
    }

    /** One row of the journal. {@code actorUserId} is empty when the caller was not identified. */
    record Entry(UUID id, Instant occurredAt, UUID deliveryId, UUID tenantId, HandoverStep step, Outcome outcome,
                 UUID actorUserId) { }

    /** Filters of a reading; every field but {@code limit}/{@code offset} may be {@code null}. */
    record Query(UUID deliveryId, HandoverStep step, Outcome outcome, UUID actorUserId, Instant from, Instant to,
                 int limit, int offset) { }

    Mono<Void> append(UUID deliveryId, UUID tenantId, HandoverStep step, Outcome outcome, UUID actorUserId);

    /** Entries matching the query, the latest first (at most 200 per call). */
    Flux<Entry> find(Query query);
}
