package com.yowyob.kernel.event.application.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import com.yowyob.kernel.event.application.port.in.PublishEventBatchUseCase;
import com.yowyob.kernel.event.application.port.in.PublishEventUseCase;
import com.yowyob.kernel.event.application.port.out.EventEnvelopeRepository;
import com.yowyob.kernel.event.application.port.out.EventMetricsPort;
import com.yowyob.kernel.event.application.port.out.KafkaPublisherPort;
import com.yowyob.kernel.event.domain.model.DomainEventEnvelope;

import java.util.List;
import java.util.Objects;

/**
 * Application service that implements the event publishing use cases.
 *
 * <p>Persists the {@link DomainEventEnvelope} (event store, kept for audit/
 * replay via {@code EventQueryService}/{@code ReplayEventService}) then
 * publishes to Kafka directly in the same call. Whatever did not end PUBLISHED is taken over afterwards by
 * {@link OutboxRelayService} (automatic retries with backoff, then a dead-letter entry), decided 2026-11-26 (R2).
 *
 * <p><b>2026-09-18 decision:</b> the transactional-outbox-plus-poller
 * mechanism ({@code OutboxPollerService}, not wired, its {@code outbox_entries} table unused) was decommissioned
 * by explicit request. Since 2026-11-26 the relay above restores the at-least-once guarantee: if
 * Kafka is unavailable when {@link #publish} is called, the publish fails and
 * the envelope is marked {@code FAILED}, then retried by the relay until it becomes DEAD (dead-letter,
 * manual replay). Also note the direct publish only protects against Kafka being
 * down: {@code envelope.save()} and the Kafka publish happen inside this
 * method's own transaction, so if the *caller's* enclosing business
 * transaction later rolls back for an unrelated reason, the Kafka message
 * may already have gone out for a write that never actually committed — the
 * old outbox pattern prevented that too; this trade-off is inherent to
 * publishing directly instead of relaying through a table.
 */
@Service
public class EventPublisherService implements PublishEventUseCase, PublishEventBatchUseCase {

    private final EventEnvelopeRepository envelopeRepository;
    private final KafkaPublisherPort      kafkaPublisher;
    private final EventMetricsPort        metrics;

    public EventPublisherService(
            final EventEnvelopeRepository envelopeRepository,
            final KafkaPublisherPort kafkaPublisher,
            final EventMetricsPort metrics) {
        this.envelopeRepository = Objects.requireNonNull(envelopeRepository);
        this.kafkaPublisher     = Objects.requireNonNull(kafkaPublisher);
        this.metrics            = Objects.requireNonNull(metrics);
    }

    // ── PublishEventUseCase ──────────────────────────────────────────────────

    /**
     * {@inheritDoc}
     *
     * <p>Persists the envelope, then publishes it to Kafka directly — no
     * outbox entry is created.
     */
    @Override
    @Transactional
    public Mono<Void> publish(final DomainEventEnvelope envelope) {
        Objects.requireNonNull(envelope, "envelope must not be null");

        return envelopeRepository.save(envelope)
            .flatMap(this::publishDirectly);
    }

    // ── PublishEventBatchUseCase ─────────────────────────────────────────────

    /**
     * {@inheritDoc}
     *
     * <p>All envelopes are bulk-saved, then each is published to Kafka
     * directly. A failure publishing one envelope does not stop the rest of
     * the batch — each is isolated via {@code onErrorResume} inside
     * {@link #publishDirectly}.
     */
    @Override
    @Transactional
    public Mono<Integer> publishAll(final List<DomainEventEnvelope> envelopes) {
        Objects.requireNonNull(envelopes, "envelopes must not be null");
        if (envelopes.isEmpty()) {
            throw new IllegalArgumentException("Cannot publish an empty batch");
        }

        // Publish the envelopes AS PERSISTED, not the in-memory ones: the insert assigns the row its
        // optimistic-lock version, and updateStatus only matches the persisted version. Using the
        // originals left every batch-published envelope PENDING even though Kafka had the record.
        return Flux.fromIterable(envelopes)
            .concatMap(envelopeRepository::save)
            .concatMap(saved -> publishDirectly(saved).thenReturn(saved))
            .count()
            .map(Long::intValue);
    }

    // ── Internal ──────────────────────────────────────────────────────────

    /**
     * Publishes one envelope to Kafka and persists the resulting status —
     * PUBLISHED on success, FAILED on error (see class Javadoc for what
     * happens to a failed envelope now that nothing retries it).
     */
    private Mono<Void> publishDirectly(final DomainEventEnvelope envelope) {
        long startMs = System.currentTimeMillis();

        // Defer: a port that throws instead of signalling must still end as a FAILED envelope, not a failed publish.
        return Mono.defer(() -> kafkaPublisher.publish(envelope))
            .then(Mono.defer(() -> {
                long elapsed = System.currentTimeMillis() - startMs;
                envelope.markPublished();
                metrics.recordPublished(envelope, elapsed);
                return envelopeRepository.updateStatus(
                    envelope.getId(), envelope.getStatus(), envelope.getPublishedAt(),
                    null, envelope.getRetryCount(), envelope.getVersion());
            }))
            .onErrorResume(error -> {
                metrics.recordFailed(envelope, error.getClass().getSimpleName());
                envelope.markFailed(error.getMessage());
                return envelopeRepository.updateStatus(
                    envelope.getId(), envelope.getStatus(), null,
                    error.getMessage(), envelope.getRetryCount(), envelope.getVersion());
            })
            .then();
    }
}
