package com.yowyob.tiibntick.core.notify.application.port.out;

import com.yowyob.tiibntick.core.notify.domain.model.OutboxEntry;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** The durable outbox of the automatic sending system. */
public interface INotifyOutboxStore {

    Mono<OutboxEntry> insert(OutboxEntry entry);

    /** Rows due now (PENDING, RETRY, HELD, SCHEDULED, and SENDING rows abandoned by a crashed worker), claimed as SENDING. */
    Flux<OutboxEntry> claimDue(int limit, Duration abandonedAfter);

    /** GROUPED rows whose window is over, claimed as SENDING (to be sent as one digest). */
    Flux<OutboxEntry> claimGroupsDue(int limit);

    Mono<Void> markSent(UUID id, List<String> channels);

    Mono<Void> markRetry(UUID id, int attempts, Instant nextAt, String error);

    Mono<Void> markDead(UUID id, int attempts, String error);

    /** Puts a claimed row back on hold until {@code until} (the quiet hours are not over). */
    Mono<Void> markHeld(UUID id, Instant until, String reason);

    Mono<Void> markMerged(List<UUID> ids);

    Mono<Void> markTracked(UUID id);

    /** Messages of this person (not critical, not secret) sent or under way since {@code since}. */
    Mono<Long> countSentSince(UUID userId, Instant since);

    /** Messages of this person with this template sent, under way or grouped since {@code since}. */
    Mono<Long> countSameSince(UUID userId, String templateKey, Instant since);

    /** True when a row with this key was recorded within the window (and was not suppressed, cancelled or dead). */
    Mono<Boolean> seenSince(String dedupeKey, Instant since);

    /** Cancels the scheduled row with this key, if any; true when one was cancelled. */
    Mono<Boolean> cancelScheduled(String scheduleKey);

    Mono<OutboxEntry> findById(UUID id);

    Flux<OutboxEntry> list(OutboxEntry.Status status, int limit, int offset);

    /** DEAD or CANCELLED → PENDING now; false when the row is in another state. */
    Mono<Boolean> replay(UUID id);

    Mono<Boolean> cancel(UUID id);

    /** Critical or secret rows SENT between the two instants that have not been tracked yet. */
    Flux<OutboxEntry> sentToTrack(Instant olderThan, Instant newerThan, int limit);

    /** Number of rows by status since {@code since}. */
    Mono<Map<String, Long>> countByStatusSince(Instant since);

    /** Rows by template since {@code since}, most frequent first. */
    Mono<Map<String, Long>> countByTemplateSince(Instant since, int limit);
}
