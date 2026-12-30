package com.yowyob.kernel.event.application.service;

import com.yowyob.kernel.event.application.port.out.EventEnvelopeRepository;
import com.yowyob.kernel.event.application.port.out.EventMetricsPort;
import com.yowyob.kernel.event.application.port.out.KafkaPublisherPort;
import com.yowyob.kernel.event.domain.enums.EnvelopeStatus;
import com.yowyob.kernel.event.domain.model.DomainEventEnvelope;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.ReactiveTransaction;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.reactive.AbstractReactiveTransactionManager;
import org.springframework.transaction.reactive.GenericReactiveTransaction;
import org.springframework.transaction.reactive.TransactionSynchronizationManager;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** D-380: the Kafka send follows the commit of the caller's transaction, never a rollback. */
@DisplayName("publish() inside a transaction: sent after the commit, not at all after a rollback")
class EventPublisherAfterCommitTest {

    /** A transaction manager that only records what happened. */
    static class RecordingManager extends AbstractReactiveTransactionManager {
        final List<String> log = new ArrayList<>();

        @Override protected Object doGetTransaction(TransactionSynchronizationManager sync) { return new Object(); }
        @Override protected Mono<Void> doBegin(TransactionSynchronizationManager sync, Object tx, TransactionDefinition def) { return Mono.fromRunnable(() -> log.add("begin")); }
        @Override protected Mono<Void> doCommit(TransactionSynchronizationManager sync, GenericReactiveTransaction status) { return Mono.fromRunnable(() -> log.add("commit")); }
        @Override protected Mono<Void> doRollback(TransactionSynchronizationManager sync, GenericReactiveTransaction status) { return Mono.fromRunnable(() -> log.add("rollback")); }
    }

    private final EventEnvelopeRepository repository = mock(EventEnvelopeRepository.class);
    private final KafkaPublisherPort kafka = mock(KafkaPublisherPort.class);
    private final EventMetricsPort metrics = mock(EventMetricsPort.class);
    private final EventPublisherService service = new EventPublisherService(repository, kafka, metrics);
    private final RecordingManager manager = new RecordingManager();
    private final TransactionalOperator tx = TransactionalOperator.create(manager);

    private DomainEventEnvelope envelope() {
        return DomainEventEnvelope.wrap().correlationId(UUID.randomUUID().toString()).eventType("T").aggregateId("a")
                .aggregateType("A").tenantId("t").solutionCode("TNT").payload("{}").kafkaTopic("topic").build();
    }

    private void stub(DomainEventEnvelope e) {
        when(repository.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(repository.updateStatus(any(), any(), any(), any(), anyInt(), anyInt())).thenReturn(Mono.just(1));
        when(kafka.publish(e)).thenAnswer(i -> Mono.fromRunnable(() -> manager.log.add("kafka")));
    }

    @Test
    @DisplayName("the send comes after the commit and the envelope ends PUBLISHED")
    void sentAfterCommit() {
        DomainEventEnvelope e = envelope();
        stub(e);
        StepVerifier.create(tx.transactional(service.publish(e))).verifyComplete();
        assertThat(manager.log).containsExactly("begin", "commit", "kafka");
        verify(repository).updateStatus(eq(e.getId()), eq(EnvelopeStatus.PUBLISHED), any(), any(), anyInt(), anyInt());
    }

    @Test
    @DisplayName("a rollback after publish() sends nothing: no event for a write that never happened")
    void rollbackSendsNothing() {
        DomainEventEnvelope e = envelope();
        stub(e);
        StepVerifier.create(tx.transactional(service.publish(e).then(Mono.<Void>error(new IllegalStateException("business failure")))))
                .expectError(IllegalStateException.class).verify();
        assertThat(manager.log).containsExactly("begin", "rollback");
        verify(kafka, never()).publish(any());
        verify(repository, never()).updateStatus(any(), eq(EnvelopeStatus.PUBLISHED), any(), any(), anyInt(), anyInt());
    }

    @Test
    @DisplayName("a batch inside a transaction is sent after the commit, in order")
    void batchSentAfterCommit() {
        DomainEventEnvelope a = envelope(), b = envelope();
        when(repository.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(repository.updateStatus(any(), any(), any(), any(), anyInt(), anyInt())).thenReturn(Mono.just(1));
        when(kafka.publish(a)).thenAnswer(i -> Mono.fromRunnable(() -> manager.log.add("kafka-a")));
        when(kafka.publish(b)).thenAnswer(i -> Mono.fromRunnable(() -> manager.log.add("kafka-b")));
        StepVerifier.create(tx.transactional(service.publishAll(List.of(a, b)))).expectNext(2).verifyComplete();
        assertThat(manager.log).containsExactly("begin", "commit", "kafka-a", "kafka-b");
    }
}
