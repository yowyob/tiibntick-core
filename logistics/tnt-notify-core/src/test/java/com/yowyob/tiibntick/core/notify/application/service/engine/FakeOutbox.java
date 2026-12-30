package com.yowyob.tiibntick.core.notify.application.service.engine;

import com.yowyob.tiibntick.core.notify.application.port.out.INotifyOutboxStore;
import com.yowyob.tiibntick.core.notify.domain.model.OutboxEntry;
import com.yowyob.tiibntick.core.notify.domain.model.OutboxEntry.Status;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** In-memory outbox for the engine tests (same contract as the R2DBC adapter, without the locking). */
class FakeOutbox implements INotifyOutboxStore {

    final List<OutboxEntry> rows = new ArrayList<>();

    private void update(UUID id, UnaryOperator<OutboxEntry> f) {
        rows.replaceAll(r -> r.id().equals(id) ? f.apply(r) : r);
    }

    /** Every waiting row becomes due now. */
    void makeDue() {
        rows.replaceAll(r -> new OutboxEntry(r.id(), r.audience(), r.userId(), r.templateKey(), r.notifyKind(), r.payload(),
                r.status(), r.attempts(), Instant.now().minusSeconds(1), r.createdAt(), r.updatedAt(), r.sentAt(),
                r.sentChannels(), r.lastError(), r.holdReason(), r.dedupeKey(), r.groupKey(), r.scheduleKey(), r.tracked()));
    }

    private static OutboxEntry with(OutboxEntry r, Status s, int attempts, Instant at, Instant sentAt, String channels,
                                    String error, String hold) {
        return new OutboxEntry(r.id(), r.audience(), r.userId(), r.templateKey(), r.notifyKind(), r.payload(), s, attempts,
                at == null ? r.availableAt() : at, r.createdAt(), Instant.now(), sentAt == null ? r.sentAt() : sentAt,
                channels == null ? r.sentChannels() : channels, error == null ? r.lastError() : error,
                hold == null ? r.holdReason() : hold, r.dedupeKey(), r.groupKey(), r.scheduleKey(), r.tracked());
    }

    @Override
    public Mono<OutboxEntry> insert(OutboxEntry e) {
        rows.add(e);
        return Mono.just(e);
    }

    @Override
    public Flux<OutboxEntry> claimDue(int limit, Duration abandonedAfter) {
        List<OutboxEntry> due = rows.stream().filter(r -> (r.status() == Status.PENDING || r.status() == Status.RETRY
                || r.status() == Status.HELD || r.status() == Status.SCHEDULED) && !r.availableAt().isAfter(Instant.now()))
                .limit(limit).toList();
        due.forEach(r -> update(r.id(), x -> with(x, Status.SENDING, x.attempts(), null, null, null, null, null)));
        return Flux.fromIterable(due);
    }

    @Override
    public Flux<OutboxEntry> claimGroupsDue(int limit) {
        List<OutboxEntry> due = rows.stream().filter(r -> r.status() == Status.GROUPED && !r.availableAt().isAfter(Instant.now()))
                .limit(limit).toList();
        due.forEach(r -> update(r.id(), x -> with(x, Status.SENDING, x.attempts(), null, null, null, null, null)));
        return Flux.fromIterable(due);
    }

    @Override
    public Mono<Void> markSent(UUID id, List<String> channels) {
        update(id, r -> with(r, Status.SENT, r.attempts(), null, Instant.now(), String.join(",", channels), null, null));
        return Mono.empty();
    }

    @Override
    public Mono<Void> markRetry(UUID id, int attempts, Instant nextAt, String error) {
        update(id, r -> with(r, Status.RETRY, attempts, nextAt, null, null, error, null));
        return Mono.empty();
    }

    @Override
    public Mono<Void> markDead(UUID id, int attempts, String error) {
        update(id, r -> with(r, Status.DEAD, attempts, null, null, null, error, null));
        return Mono.empty();
    }

    @Override
    public Mono<Void> markHeld(UUID id, Instant until, String reason) {
        update(id, r -> with(r, Status.HELD, r.attempts(), until, null, null, null, reason));
        return Mono.empty();
    }

    @Override
    public Mono<Void> markMerged(List<UUID> ids) {
        ids.forEach(i -> update(i, r -> with(r, Status.MERGED, r.attempts(), null, null, null, null, null)));
        return Mono.empty();
    }

    @Override
    public Mono<Void> markTracked(UUID id) {
        return Mono.empty();
    }

    @Override
    public Mono<Long> countSentSince(UUID userId, Instant since) {
        return Mono.just(rows.stream().filter(r -> userId.equals(r.userId()) && r.createdAt().isAfter(since)
                && !"CRITICAL".equals(r.notifyKind()) && !"SECRET".equals(r.notifyKind())
                && (r.status() == Status.SENT || r.status() == Status.SENDING)).count());
    }

    @Override
    public Mono<Long> countSameSince(UUID userId, String templateKey, Instant since) {
        return Mono.just(rows.stream().filter(r -> userId.equals(r.userId()) && templateKey.equals(r.templateKey())
                && r.createdAt().isAfter(since) && (r.status() == Status.SENT || r.status() == Status.SENDING
                || r.status() == Status.GROUPED)).count());
    }

    @Override
    public Mono<Boolean> seenSince(String dedupeKey, Instant since) {
        return Mono.just(rows.stream().anyMatch(r -> dedupeKey.equals(r.dedupeKey()) && r.createdAt().isAfter(since)
                && r.status() != Status.SUPPRESSED && r.status() != Status.CANCELLED && r.status() != Status.DEAD));
    }

    @Override
    public Mono<Boolean> cancelScheduled(String key) {
        boolean any = rows.removeIf(r -> key.equals(r.scheduleKey()) && r.status() == Status.SCHEDULED);
        return Mono.just(any);
    }

    @Override
    public Mono<OutboxEntry> findById(UUID id) {
        return Mono.justOrEmpty(rows.stream().filter(r -> r.id().equals(id)).findFirst());
    }

    @Override
    public Flux<OutboxEntry> list(Status status, int limit, int offset) {
        return Flux.fromIterable(rows.stream().filter(r -> status == null || r.status() == status).skip(offset).limit(limit).toList());
    }

    @Override
    public Mono<Boolean> replay(UUID id) {
        boolean ok = rows.stream().anyMatch(r -> r.id().equals(id) && r.status() == Status.DEAD && r.payload() != null);
        if (ok) {
            update(id, r -> with(r, Status.PENDING, 0, Instant.now(), null, null, null, null));
        }
        return Mono.just(ok);
    }

    @Override
    public Mono<Boolean> cancel(UUID id) {
        boolean ok = rows.stream().anyMatch(r -> r.id().equals(id) && (r.status() == Status.PENDING || r.status() == Status.RETRY
                || r.status() == Status.HELD || r.status() == Status.GROUPED || r.status() == Status.SCHEDULED));
        if (ok) {
            update(id, r -> with(r, Status.CANCELLED, r.attempts(), null, null, null, null, null));
        }
        return Mono.just(ok);
    }

    @Override
    public Flux<OutboxEntry> sentToTrack(Instant olderThan, Instant newerThan, int limit) {
        return Flux.empty();
    }

    @Override
    public Mono<Map<String, Long>> countByStatusSince(Instant since) {
        return Mono.just(rows.stream().collect(Collectors.groupingBy(r -> r.status().name(), LinkedHashMap::new,
                Collectors.counting())));
    }

    @Override
    public Mono<Map<String, Long>> countByTemplateSince(Instant since, int limit) {
        return Mono.just(rows.stream().collect(Collectors.groupingBy(OutboxEntry::templateKey, LinkedHashMap::new,
                Collectors.counting())));
    }
}
