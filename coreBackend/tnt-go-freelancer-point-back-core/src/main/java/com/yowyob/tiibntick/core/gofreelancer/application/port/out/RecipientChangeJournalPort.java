package com.yowyob.tiibntick.core.gofreelancer.application.port.out;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.RecipientChange;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** The append-only journal of recipient changes (D-315 Q7): lines are written once and never edited. */
public interface RecipientChangeJournalPort {

    Mono<Void> record(RecipientChange change);

    /** The lines of one need, oldest first. */
    Flux<RecipientChange> findByNeed(UUID deliveryNeedId);

    /** Supplements still to settle (fee status {@code DUE}), oldest first: what an administrator decides on. */
    Flux<RecipientChange> findDue(int limit, long offset);

    /** One line by id, for the administrator's decision. */
    Mono<RecipientChange> findById(UUID id);

    /**
     * Settles a supplement still due: {@code PAID} or {@code WAIVED}. The line is otherwise never edited; the decision
     * is in the administration journal. {@code false} when the line is unknown or no longer due.
     */
    Mono<Boolean> settle(UUID id, String feeStatus);
}
