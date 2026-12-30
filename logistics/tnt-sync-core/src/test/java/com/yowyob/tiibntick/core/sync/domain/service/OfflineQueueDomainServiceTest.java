package com.yowyob.tiibntick.core.sync.domain.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.sync.application.port.out.IEntityVersionRepository;
import com.yowyob.tiibntick.core.sync.application.port.out.IOfflineOperationRepository;
import com.yowyob.tiibntick.core.sync.application.port.out.ISyncEventPublisher;
import com.yowyob.tiibntick.core.sync.domain.model.EntityVersionRecord;
import com.yowyob.tiibntick.core.sync.domain.model.OfflineOpId;
import com.yowyob.tiibntick.core.sync.domain.model.OfflineOperation;
import com.yowyob.tiibntick.core.sync.domain.model.enums.ConflictResolution;
import com.yowyob.tiibntick.core.sync.domain.model.enums.DeltaOperation;
import com.yowyob.tiibntick.core.sync.domain.model.enums.OfflineOpStatus;
import com.yowyob.tiibntick.core.sync.domain.model.enums.OfflineOpType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;

import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
class OfflineQueueDomainServiceTest {

    @Mock private IOfflineOperationRepository operationRepository;
    @Mock private IEntityVersionRepository entityVersionRepository;
    @Mock private ISyncEventPublisher eventPublisher;

    private OfflineQueueDomainService service;
    private ConflictResolverService conflictResolver;

    private static final LocalDateTime NOW = LocalDateTime.now();

    @BeforeEach
    void setUp() {
        conflictResolver = new ConflictResolverService(ConflictResolverService.Strategy.LWW);
        service = new OfflineQueueDomainService(operationRepository, entityVersionRepository, conflictResolver,
                eventPublisher, List.of(), new ObjectMapper());
        when(operationRepository.save(any())).thenReturn(Mono.empty());
        when(eventPublisher.publish(any())).thenReturn(Mono.empty());
    }

    private OfflineOperation buildOp(String aggregateId, LocalDateTime localTs) {
        return new OfflineOperation(
                OfflineOpId.generate(), "user1", "tenant-A", "device1",
                OfflineOpType.MISSION_STATUS_UPDATE,
                "MISSION", aggregateId,
                "{\"status\":\"PICKED_UP\"}", localTs, 1L);
    }

    @Test
    @DisplayName("processOperations() returns empty result for empty list")
    void processEmptyListReturnsEmpty() {
        StepVerifier.create(service.processOperations(List.of(), "session-1"))
                .assertNext(result -> {
                    assertThat(result.applied()).isEqualTo(0);
                    assertThat(result.conflicts()).isEqualTo(0);
                    assertThat(result.discarded()).isEqualTo(0);
                })
                .verifyComplete();

        verify(operationRepository, never()).save(any());
    }

    @Test
    @DisplayName("processOperations() applies new operations without conflict")
    void processOperationsAppliesNew() {
        when(entityVersionRepository.findCurrent("tenant-A", "MISSION", "M-001")).thenReturn(Mono.empty());
        when(entityVersionRepository.upsert(any())).thenReturn(Mono.empty());

        OfflineOperation op = buildOp("M-001", NOW.minusMinutes(5));

        StepVerifier.create(service.processOperations(List.of(op), "session-1"))
                .assertNext(result -> {
                    assertThat(result.applied()).isEqualTo(1);
                    assertThat(result.conflicts()).isEqualTo(0);
                })
                .verifyComplete();

        assertThat(op.getStatus()).isEqualTo(OfflineOpStatus.APPLIED);
    }

    @Test
    @DisplayName("processOperations() detects conflict when server is newer — server wins with LWW")
    void processOperationsDetectsConflictServerWins() {
        EntityVersionRecord serverVersion = new EntityVersionRecord(
                "tenant-A", "MISSION", "M-002", 1000L,
                DeltaOperation.STATUS_CHANGED, "{\"status\":\"IN_TRANSIT\"}",
                NOW.plusMinutes(10), "server-system");

        when(entityVersionRepository.findCurrent("tenant-A", "MISSION", "M-002")).thenReturn(Mono.just(serverVersion));
        when(entityVersionRepository.upsert(any())).thenReturn(Mono.empty());

        OfflineOperation op = buildOp("M-002", NOW); // older than server

        StepVerifier.create(service.processOperations(List.of(op), "session-1"))
                .assertNext(result -> {
                    assertThat(result.conflicts()).isEqualTo(1);
                    assertThat(result.conflictRecords()).hasSize(1);
                    assertThat(result.conflictRecords().get(0).resolution()).isEqualTo(ConflictResolution.SERVER_WINS);
                })
                .verifyComplete();
    }

    /*@Test
    @DisplayName("processOperations() client wins when client is newer")
    void processOperationsClientWinsWhenNewer() {
        EntityVersionRecord serverVersion = new EntityVersionRecord(
                "tenant-A", "MISSION", "M-003", 1000L,
                DeltaOperation.STATUS_CHANGED, "{\"status\":\"CREATED\"}",
                NOW.minusMinutes(30), "server-system");

        when(entityVersionRepository.findCurrent("tenant-A", "MISSION", "M-003")).thenReturn(Mono.just(serverVersion));
        when(entityVersionRepository.upsert(any())).thenReturn(Mono.empty());

        OfflineOperation op = buildOp("M-003", NOW.minusMinutes(10)); // newer than server

        StepVerifier.create(service.processOperations(List.of(op), "session-1"))
                .assertNext(result -> {
                    assertThat(result.conflictRecords().get(0).resolution()).isEqualTo(ConflictResolution.CLIENT_WINS);
                })
                .verifyComplete();

        assertThat(op.getStatus()).isEqualTo(OfflineOpStatus.APPLIED);
    } */

    @Test
    @DisplayName("processOperations() applies client operation when client is newer (no conflict)")
    void processOperationsAppliesWhenClientIsNewer() {
        EntityVersionRecord serverVersion = new EntityVersionRecord(
                "tenant-A", "MISSION", "M-003", 1000L,
                DeltaOperation.STATUS_CHANGED, "{\"status\":\"CREATED\"}",
                NOW.minusMinutes(30), "server-system");

        when(entityVersionRepository.findCurrent("tenant-A", "MISSION", "M-003")).thenReturn(Mono.just(serverVersion));
        when(entityVersionRepository.upsert(any())).thenReturn(Mono.empty());

        OfflineOperation op = buildOp("M-003", NOW.minusMinutes(10)); // newer than server

        StepVerifier.create(service.processOperations(List.of(op), "session-1"))
                .assertNext(result -> {
                    assertThat(result.applied()).isEqualTo(1);
                    assertThat(result.conflicts()).isEqualTo(0);
                    assertThat(result.discarded()).isEqualTo(0);
                    assertThat(result.conflictRecords()).isEmpty();
                })
                .verifyComplete();

        assertThat(op.getStatus()).isEqualTo(OfflineOpStatus.APPLIED);
    }

    @Test
    @DisplayName("processOperations() processes multiple ops in sequence number order")
    void processOperationsRespectSequenceOrder() {
        when(entityVersionRepository.findCurrent(any(), any(), any())).thenReturn(Mono.empty());
        when(entityVersionRepository.upsert(any())).thenReturn(Mono.empty());

        OfflineOperation op1 = new OfflineOperation(OfflineOpId.generate(), "user1", "tenant-A", "d1",
                OfflineOpType.GPS_UPDATE, "GPS", "gps-1", "{}", NOW.minusMinutes(2), 1L);
        OfflineOperation op2 = new OfflineOperation(OfflineOpId.generate(), "user1", "tenant-A", "d1",
                OfflineOpType.MISSION_STATUS_UPDATE, "MISSION", "M-001", "{}", NOW.minusMinutes(1), 2L);
        OfflineOperation op3 = new OfflineOperation(OfflineOpId.generate(), "user1", "tenant-A", "d1",
                OfflineOpType.PACKAGE_SCAN, "PACKAGE", "PKG-001", "{}", NOW, 3L);

        // Submit in reverse order
        StepVerifier.create(service.processOperations(List.of(op3, op1, op2), "session-order"))
                .assertNext(result -> assertThat(result.applied()).isEqualTo(3))
                .verifyComplete();
    }

    // ── one refused operation never empties the rest of the queue (D-233, D-332) ───────────────────

    private OfflineQueueDomainService serviceRefusing(java.util.function.Function<OfflineOperation, RuntimeException> refusal) {
        com.yowyob.tiibntick.core.sync.application.port.out.IOfflineOperationApplier applier =
                new com.yowyob.tiibntick.core.sync.application.port.out.IOfflineOperationApplier() {
                    @Override public boolean supports(String aggregateType) { return "THING".equals(aggregateType); }
                    @Override public Mono<String> apply(OfflineOperation op) {
                        RuntimeException refused = refusal.apply(op);
                        return refused == null ? Mono.just("{}") : Mono.error(refused);
                    }
                };
        return new OfflineQueueDomainService(operationRepository, entityVersionRepository, conflictResolver,
                eventPublisher, List.of(applier), new ObjectMapper());
    }

    private OfflineOperation thing(String id, long sequence) {
        return new OfflineOperation(OfflineOpId.generate(), "user1", "tenant-A", "d1", OfflineOpType.FORM_SUBMISSION,
                "THING", id, "{}", NOW.minusMinutes(1), sequence);
    }

    @Test
    @DisplayName("an identity refusal on the second of three operations is reported by operation id with its scope; the others are applied")
    void identityRefusalOnOneOperationKeepsTheRestOfTheQueue() {
        when(entityVersionRepository.findCurrent(any(), any(), any())).thenReturn(Mono.empty());
        when(entityVersionRepository.upsert(any())).thenReturn(Mono.empty());
        when(operationRepository.isAlreadyApplied(any())).thenReturn(Mono.just(false));
        OfflineOperation first = thing("T-1", 1), second = thing("T-2", 2), third = thing("T-3", 3);
        var service = serviceRefusing(op -> op.getAggregateId().equals("T-2")
                ? new com.yowyob.tiibntick.core.auth.domain.exception.IdentityRequiredException(
                        com.yowyob.tiibntick.core.auth.domain.model.IdentityScope.DELIVERY) : null);

        StepVerifier.create(service.processOperations(List.of(third, second, first), "s"))
                .assertNext(result -> {
                    assertThat(result.applied()).isEqualTo(2);
                    assertThat(result.discarded()).isEqualTo(1);
                    assertThat(result.rejections()).singleElement().satisfies(r -> {
                        assertThat(r.operationId()).isEqualTo(second.getId().value());
                        assertThat(r.aggregateId()).isEqualTo("T-2");
                        assertThat(r.code()).isEqualTo("IDENTITY_REQUIRED");
                        assertThat(r.details()).containsEntry("scope", "DELIVERY");
                    });
                }).verifyComplete();

        assertThat(first.getStatus()).isEqualTo(OfflineOpStatus.APPLIED);
        assertThat(third.getStatus()).isEqualTo(OfflineOpStatus.APPLIED);
        assertThat(second.getStatus()).isNotEqualTo(OfflineOpStatus.APPLIED);
    }

    @Test
    @DisplayName("a deliberate refusal carries its code and details; an accident is not reported as a refusal")
    void refusalsAreReportedAccidentsAreNot() {
        when(entityVersionRepository.findCurrent(any(), any(), any())).thenReturn(Mono.empty());
        when(entityVersionRepository.upsert(any())).thenReturn(Mono.empty());
        when(operationRepository.isAlreadyApplied(any())).thenReturn(Mono.just(false));
        var service = serviceRefusing(op -> switch (op.getAggregateId()) {
            case "T-1" -> new com.yowyob.tiibntick.core.sync.application.port.out.OfflineOperationRejectedException(
                    "ROLE_FORBIDDEN", "not yours", java.util.Map.of("resource", "listing"), null);
            case "T-2" -> new IllegalStateException("boom");
            default -> null;
        });

        StepVerifier.create(service.processOperations(List.of(thing("T-1", 1), thing("T-2", 2), thing("T-3", 3)), "s"))
                .assertNext(result -> {
                    assertThat(result.applied()).isEqualTo(1);
                    assertThat(result.discarded()).isEqualTo(2);
                    assertThat(result.rejections()).singleElement().satisfies(r -> {
                        assertThat(r.code()).isEqualTo("ROLE_FORBIDDEN");
                        assertThat(r.details()).containsEntry("resource", "listing");
                    });
                }).verifyComplete();
    }

    private OfflineOperation opBy(String userId, String aggregateId, String payload) {
        return new OfflineOperation(
                OfflineOpId.generate(), userId, "tenant-A", "device1",
                OfflineOpType.MISSION_STATUS_UPDATE,
                "MISSION", aggregateId, payload, NOW.minusMinutes(5), 1L);
    }

    @Test
    @DisplayName("D-362: the author of a pushed operation reads the row it creates")
    void authorReadsTheRowItCreates() {
        String author = java.util.UUID.randomUUID().toString();
        when(entityVersionRepository.findCurrent("tenant-A", "MISSION", "M-NEW")).thenReturn(Mono.empty());
        when(entityVersionRepository.upsert(any())).thenReturn(Mono.empty());

        StepVerifier.create(service.processOperations(List.of(opBy(author, "M-NEW", "{\"status\":\"X\"}")), "s"))
                .expectNextCount(1).verifyComplete();

        var captor = org.mockito.ArgumentCaptor.forClass(EntityVersionRecord.class);
        verify(entityVersionRepository).upsert(captor.capture());
        assertThat(captor.getValue().scopeKeys()).containsExactly("u:" + author);
        assertThat(captor.getValue().mergeScope()).isTrue();
    }

    @Test
    @DisplayName("D-362: a pushed operation on an existing aggregate does not open it to its author")
    void authorDoesNotOpenSomeoneElsesRow() {
        String author = java.util.UUID.randomUUID().toString();
        EntityVersionRecord existing = new EntityVersionRecord("tenant-A", "MISSION", "M-OLD", 1L,
                DeltaOperation.CREATED, "{}", NOW.minusDays(1), "x", List.of("u:owner"), false);
        when(entityVersionRepository.findCurrent("tenant-A", "MISSION", "M-OLD")).thenReturn(Mono.just(existing));
        when(entityVersionRepository.upsert(any())).thenReturn(Mono.empty());

        StepVerifier.create(service.processOperations(List.of(opBy(author, "M-OLD", "{\"status\":\"X\"}")), "s"))
                .expectNextCount(1).verifyComplete();

        var captor = org.mockito.ArgumentCaptor.forClass(EntityVersionRecord.class);
        verify(entityVersionRepository, org.mockito.Mockito.atLeastOnce()).upsert(captor.capture());
        assertThat(captor.getValue().scopeKeys()).doesNotContain("u:" + author);
    }
}
