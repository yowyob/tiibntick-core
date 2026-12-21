package com.yowyob.tiibntick.bootstrap.health;

import com.yowyob.tiibntick.core.roles.application.port.out.RoleSyncOutboxRepository;
import com.yowyob.tiibntick.core.roles.domain.model.RoleSyncAggregateType;
import com.yowyob.tiibntick.core.roles.domain.model.RoleSyncOperation;
import com.yowyob.tiibntick.core.roles.domain.model.RoleSyncOutboxEntry;
import com.yowyob.tiibntick.core.roles.domain.model.RoleSyncOutboxSummary;
import com.yowyob.tiibntick.core.roles.domain.model.RoleSyncStatus;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.health.actuate.endpoint.SimpleStatusAggregator;
import org.springframework.boot.health.contributor.Status;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Lot C-20.2 — a DEAD Kernel role-sync entry is visible both as a gauge and as a degraded
 * health status. The DEAD entry is written through the outbox port's {@code save} by the
 * test itself, the same call {@code KernelRoleSyncWorker} makes when retries run out.
 *
 * <p>Counts now come from {@code summarise()}, which the real adapter answers with grouped SQL
 * aggregates; the in-memory fake below plays that part. The indicator must never read a count
 * by loading rows — see {@link RoleSyncOutboxSummary} for what that cost in production.
 */
class TntRoleSyncOutboxHealthIndicatorTest {

    private static final UUID SYSTEM_TENANT = com.yowyob.tiibntick.common.tenant.PlatformTenant.id();

    private InMemoryOutbox outbox;
    private SimpleMeterRegistry registry;
    private TntRoleSyncOutboxHealthIndicator indicator;

    @BeforeEach
    void setUp() {
        outbox = new InMemoryOutbox();
        registry = new SimpleMeterRegistry();
        indicator = new TntRoleSyncOutboxHealthIndicator(outbox, registry);
    }

    @Test
    void emptyOutbox_up_gaugesAtZero() {
        StepVerifier.create(indicator.health())
                .assertNext(h -> {
                    assertThat(h.getStatus()).isEqualTo(Status.UP);
                    assertThat(h.getDetails()).containsEntry("dead", 0L);
                })
                .verifyComplete();

        assertThat(gauge("DEAD")).isZero();
        assertThat(gauge("RETRYING")).isZero();
    }

    @Test
    void deadEntry_degradesHealth_andGaugeReadsOne() {
        RoleSyncOutboxEntry dead = RoleSyncOutboxEntry.pending(RoleSyncOperation.PROVISION_ROLE,
                        RoleSyncAggregateType.ROLE, UUID.randomUUID(), SYSTEM_TENANT, "{\"code\":\"FREELANCER\"}")
                .asProcessing()
                .asDead("Failed to provision TiiBnTick role 'FREELANCER': 403 Forbidden from POST /api/roles");
        outbox.save(dead).block();
        outbox.save(RoleSyncOutboxEntry.pending(RoleSyncOperation.ASSIGN_ROLE,
                        RoleSyncAggregateType.ASSIGNMENT, UUID.randomUUID(), SYSTEM_TENANT, "{}")
                .asProcessing()
                .asRetrying("Role 'FREELANCER' is not provisioned", LocalDateTime.now().plusMinutes(1))).block();

        StepVerifier.create(indicator.health())
                .assertNext(h -> {
                    assertThat(h.getStatus()).isEqualTo(TntRoleSyncOutboxHealthIndicator.DEGRADED);
                    assertThat(h.getDetails())
                            .containsEntry("dead", 1L)
                            .containsEntry("retrying", 1L)
                            .containsEntry("dead_by_operation", Map.of("PROVISION_ROLE", 1L))
                            .containsEntry("oldest_dead_last_error", dead.lastError());
                })
                .verifyComplete();

        // A level, readable at any time — not an event counter.
        assertThat(gauge("DEAD")).isEqualTo(1.0);
        assertThat(gauge("RETRYING")).isEqualTo(1.0);
        assertThat(gauge("PENDING")).isZero();
    }

    /**
     * The gap this closes: before SUPERSEDED existed, the only way back to UP was to delete the
     * row, which threw away the evidence this indicator is built to keep.
     */
    @Test
    void supersededEntry_stopsDegradingHealth_andTheRowSurvives() {
        RoleSyncOutboxEntry dead = RoleSyncOutboxEntry.pending(RoleSyncOperation.PROVISION_ROLE,
                        RoleSyncAggregateType.ROLE, UUID.randomUUID(), SYSTEM_TENANT, "{\"code\":\"MEDIATOR\"}")
                .asProcessing()
                .asDead("401 Unauthorized from POST /api/auth/login (obsolete tenant)");
        outbox.save(dead).block();

        StepVerifier.create(indicator.health())
                .assertNext(h -> assertThat(h.getStatus())
                        .isEqualTo(TntRoleSyncOutboxHealthIndicator.DEGRADED))
                .verifyComplete();

        Long closed = outbox.supersedeDead(List.of(dead.id()),
                "Re-provisioned on 2026-12-07 under the correct tenant").block();
        assertThat(closed).isEqualTo(1L);

        StepVerifier.create(indicator.health())
                .assertNext(h -> {
                    assertThat(h.getStatus()).isEqualTo(Status.UP);
                    assertThat(h.getDetails())
                            .containsEntry("dead", 0L)
                            .containsEntry("superseded", 1L);
                })
                .verifyComplete();

        RoleSyncOutboxEntry kept = outbox.findByStatus(RoleSyncStatus.SUPERSEDED).blockFirst();
        assertThat(kept).isNotNull();
        assertThat(kept.id()).isEqualTo(dead.id());
        assertThat(kept.payload()).isEqualTo(dead.payload());
        assertThat(kept.lastError()).contains("401 Unauthorized").contains("Re-provisioned");
        assertThat(gauge("DEAD")).isZero();
        assertThat(gauge("SUPERSEDED")).isEqualTo(1.0);
    }

    /** A live entry must never be silenced by a stale list of ids. */
    @Test
    void supersedeDead_skipsAnEntryThatIsNoLongerDead() {
        RoleSyncOutboxEntry pending = RoleSyncOutboxEntry.pending(RoleSyncOperation.ASSIGN_ROLE,
                RoleSyncAggregateType.ASSIGNMENT, UUID.randomUUID(), SYSTEM_TENANT, "{}");
        outbox.save(pending).block();

        assertThat(outbox.supersedeDead(List.of(pending.id()), "stale list").block()).isZero();
        assertThat(outbox.findByStatus(RoleSyncStatus.PENDING).count().block()).isEqualTo(1L);
    }

    @Test
    void scheduledRefresh_updatesGaugeWithoutAnyHealthCall() {
        assertThat(gauge("DEAD")).isEqualTo(-1.0); // not measured yet
        outbox.save(RoleSyncOutboxEntry.pending(RoleSyncOperation.ASSIGN_ROLE,
                RoleSyncAggregateType.ASSIGNMENT, UUID.randomUUID(), SYSTEM_TENANT, "{}").asDead("x")).block();

        indicator.refreshGauges();

        assertThat(gauge("DEAD")).isEqualTo(1.0);
    }

    @Test
    void degraded_winsOverUp_withTheConfiguredOrder() {
        // Same order as management.endpoint.health.status.order in application.yml.
        SimpleStatusAggregator aggregator =
                new SimpleStatusAggregator("DOWN", "OUT_OF_SERVICE", "DEGRADED", "UP", "UNKNOWN");

        assertThat(aggregator.getAggregateStatus(Set.of(Status.UP, TntRoleSyncOutboxHealthIndicator.DEGRADED)))
                .isEqualTo(TntRoleSyncOutboxHealthIndicator.DEGRADED);
        assertThat(aggregator.getAggregateStatus(Set.of(Status.DOWN, TntRoleSyncOutboxHealthIndicator.DEGRADED)))
                .isEqualTo(Status.DOWN);
    }

    private double gauge(String status) {
        return registry.get(TntRoleSyncOutboxHealthIndicator.GAUGE_NAME).tag("status", status).gauge().value();
    }

    /** Minimal in-memory implementation of the outbox port. */
    private static final class InMemoryOutbox implements RoleSyncOutboxRepository {
        private final Map<UUID, RoleSyncOutboxEntry> rows = new ConcurrentHashMap<>();

        @Override
        public Mono<RoleSyncOutboxEntry> save(RoleSyncOutboxEntry entry) {
            rows.put(entry.id(), entry);
            return Mono.just(entry);
        }

        @Override
        public Flux<RoleSyncOutboxEntry> fetchPendingBatch(int batchSize) {
            return Flux.fromIterable(rows.values())
                    .filter(e -> e.status() == RoleSyncStatus.PENDING || e.status() == RoleSyncStatus.RETRYING)
                    .take(batchSize);
        }

        /** Honours the port's contract: a claim older than {@code staleAfter} goes back to RETRYING. */
        @Override
        public Mono<Long> requeueStaleClaims(java.time.Duration staleAfter) {
            java.time.LocalDateTime claimedBefore = java.time.LocalDateTime.now().minus(staleAfter);
            long requeued = 0;
            for (RoleSyncOutboxEntry entry : rows.values()) {
                if (entry.status() == RoleSyncStatus.PROCESSING
                        && entry.nextAttemptAt() != null
                        && entry.nextAttemptAt().isBefore(claimedBefore)) {
                    rows.put(entry.id(), entry.asRetrying("Claim never completed; requeued",
                            java.time.LocalDateTime.now()));
                    requeued++;
                }
            }
            return Mono.just(requeued);
        }

        @Override
        public Flux<RoleSyncOutboxEntry> findByAggregateId(UUID aggregateId) {
            return Flux.fromIterable(rows.values()).filter(e -> e.aggregateId().equals(aggregateId));
        }

        @Override
        public Flux<RoleSyncOutboxEntry> findByStatus(RoleSyncStatus status) {
            return Flux.fromIterable(rows.values()).filter(e -> e.status() == status);
        }

        /** Honours the port's contract: oldest first, bounded. */
        @Override
        public Flux<RoleSyncOutboxEntry> findDeadPage(int maxRows) {
            return Flux.fromIterable(rows.values())
                    .filter(e -> e.status() == RoleSyncStatus.DEAD)
                    .sort(Comparator.comparing(RoleSyncOutboxEntry::createdAt))
                    .take(maxRows);
        }

        /** Honours the port's contract: a row that is no longer DEAD is skipped, not rejected. */
        @Override
        public Mono<Long> supersedeDead(java.util.Collection<UUID> ids, String reason) {
            long closed = 0;
            for (UUID id : ids) {
                RoleSyncOutboxEntry entry = rows.get(id);
                if (entry != null && entry.status() == RoleSyncStatus.DEAD) {
                    rows.put(id, entry.asSuperseded(reason));
                    closed++;
                }
            }
            return Mono.just(closed);
        }

        /** Honours the port's contract: at most one row per aggregate, the most recent. */
        @Override
        public Flux<RoleSyncOutboxEntry> fetchReconciliationBatch(int bucketCount, int bucketIndex, int maxRows) {
            Map<UUID, RoleSyncOutboxEntry> newestPerAggregate = new LinkedHashMap<>();
            rows.values().stream()
                    .filter(e -> e.status() == RoleSyncStatus.PROVISIONED)
                    .filter(e -> e.operation() == RoleSyncOperation.PROVISION_ROLE
                            || e.operation() == RoleSyncOperation.ASSIGN_ROLE)
                    .sorted(Comparator.comparing(RoleSyncOutboxEntry::createdAt,
                            Comparator.nullsFirst(Comparator.naturalOrder())))
                    .forEach(e -> newestPerAggregate.put(e.aggregateId(), e));
            return Flux.fromIterable(newestPerAggregate.values()).take(maxRows);
        }

        /** Stands in for the adapter's grouped SQL aggregates. */
        @Override
        public Mono<RoleSyncOutboxSummary> summarise() {
            Map<RoleSyncStatus, Long> byStatus = rows.values().stream()
                    .collect(Collectors.groupingBy(RoleSyncOutboxEntry::status, Collectors.counting()));
            List<RoleSyncOutboxEntry> dead = rows.values().stream()
                    .filter(e -> e.status() == RoleSyncStatus.DEAD && e.createdAt() != null)
                    .sorted(Comparator.comparing(RoleSyncOutboxEntry::createdAt))
                    .toList();
            Map<RoleSyncOperation, Long> deadByOperation = dead.stream()
                    .collect(Collectors.groupingBy(RoleSyncOutboxEntry::operation, Collectors.counting()));
            RoleSyncOutboxEntry oldest = dead.isEmpty() ? null : dead.get(0);
            RoleSyncOutboxEntry newest = dead.isEmpty() ? null : dead.get(dead.size() - 1);
            return Mono.just(new RoleSyncOutboxSummary(
                    byStatus, deadByOperation,
                    oldest == null ? null : oldest.createdAt(),
                    oldest == null ? null : oldest.lastError(),
                    newest == null ? null : newest.createdAt()));
        }
    }
}
