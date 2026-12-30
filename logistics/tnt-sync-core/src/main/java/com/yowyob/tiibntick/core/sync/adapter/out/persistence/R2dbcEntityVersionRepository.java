package com.yowyob.tiibntick.core.sync.adapter.out.persistence;

import com.yowyob.tiibntick.core.sync.adapter.out.persistence.entity.EntityVersionEntity;
import com.yowyob.tiibntick.core.sync.application.port.out.IEntityVersionRepository;
import com.yowyob.tiibntick.core.sync.domain.model.EntityVersionRecord;
import com.yowyob.tiibntick.core.sync.domain.model.SyncViewer;
import com.yowyob.tiibntick.core.sync.domain.model.enums.DeltaOperation;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.data.relational.core.query.Criteria;
import org.springframework.data.relational.core.query.Query;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Repository
public class R2dbcEntityVersionRepository implements IEntityVersionRepository {

    private final R2dbcEntityTemplate template;
    private final DatabaseClient databaseClient;

    public R2dbcEntityVersionRepository(R2dbcEntityTemplate template, DatabaseClient databaseClient) {
        this.template = template;
        this.databaseClient = databaseClient;
    }

    @Override
    public Mono<Void> upsert(EntityVersionRecord record) {
        String sql = """
                INSERT INTO tnt_entity_version AS t
                    (tenant_id, aggregate_type, aggregate_id, version, operation, payload_json, updated_at,
                     updated_by_user_id, scope_keys)
                VALUES (:tenantId, :aggregateType, :aggregateId, :version, :operation, :payload, :updatedAt,
                        :updatedBy, CAST(:scopeKeys AS text[]))
                ON CONFLICT (tenant_id, aggregate_type, aggregate_id)
                DO UPDATE SET
                    version = EXCLUDED.version,
                    operation = EXCLUDED.operation,
                    payload_json = EXCLUDED.payload_json,
                    updated_at = EXCLUDED.updated_at,
                    updated_by_user_id = EXCLUDED.updated_by_user_id,
                    scope_keys = CASE
                        WHEN EXCLUDED.scope_keys IS NULL THEN t.scope_keys
                        WHEN :mergeScope THEN ARRAY(SELECT DISTINCT k FROM unnest(
                            COALESCE(t.scope_keys, CAST('{}' AS text[])) || EXCLUDED.scope_keys) AS k)
                        ELSE EXCLUDED.scope_keys END
                """;

        DatabaseClient.GenericExecuteSpec spec = databaseClient.sql(sql)
                .bind("tenantId", record.tenantId())
                .bind("aggregateType", record.aggregateType())
                .bind("aggregateId", record.aggregateId())
                .bind("version", record.version())
                .bind("operation", record.operation().name())
                .bind("payload", record.payloadJson() != null ? record.payloadJson() : "")
                .bind("updatedAt", record.updatedAt())
                .bind("updatedBy", record.updatedByUserId() != null ? record.updatedByUserId() : "system")
                .bind("mergeScope", record.mergeScope());
        spec = record.scopeKeys() == null
                ? spec.bindNull("scopeKeys", String[].class)
                : spec.bind("scopeKeys", record.scopeKeys().toArray(String[]::new));
        return spec.then();
    }

    @Override
    public Mono<EntityVersionRecord> findCurrent(String tenantId, String aggregateType, String aggregateId) {
        return template.selectOne(
                Query.query(Criteria.where("tenant_id").is(tenantId)
                        .and("aggregate_type").is(aggregateType)
                        .and("aggregate_id").is(aggregateId)),
                EntityVersionEntity.class)
                .map(EntityVersionEntity::toDomain);
    }

    @Override
    public Flux<EntityVersionRecord> findChangedSince(String tenantId, LocalDateTime since,
                                                       Set<String> filterAggregates, int limit, SyncViewer viewer) {
        // oldest change first: the page that is cut is always the most recent one, so the client's next token can resume
        // exactly where this page stopped (audit 2026-12-25, LOG-008). The scope filter is part of the query, so that a
        // page is a page of what the caller may read (D-362, LOG-018).
        boolean typed = filterAggregates != null && !filterAggregates.isEmpty();
        StringBuilder sql = new StringBuilder(SELECT_ROW)
                .append(" WHERE tenant_id = :tenantId AND updated_at > :since");
        if (typed) {
            sql.append(" AND aggregate_type = ANY(CAST(:types AS text[]))");
        }
        boolean scoped = viewer == null || !viewer.unrestricted();
        if (scoped) {
            sql.append(" AND (scope_keys && CAST(:keys AS text[]) OR aggregate_type = ANY(CAST(:wide AS text[])))");
        }
        sql.append(" ORDER BY updated_at, aggregate_id LIMIT :limit");

        DatabaseClient.GenericExecuteSpec spec = databaseClient.sql(sql.toString())
                .bind("tenantId", tenantId)
                .bind("since", since)
                .bind("limit", limit);
        if (typed) {
            spec = spec.bind("types", filterAggregates.toArray(String[]::new));
        }
        if (scoped) {
            SyncViewer who = viewer == null ? SyncViewer.nobody() : viewer;
            spec = spec.bind("keys", who.keys().toArray(String[]::new))
                    .bind("wide", who.tenantWideTypes().toArray(String[]::new));
        }
        return spec.map((row, meta) -> toRecord(row)).all();
    }

    @Override
    public Mono<Long> countChangedSince(String tenantId, LocalDateTime since, SyncViewer viewer) {
        boolean scoped = viewer == null || !viewer.unrestricted();
        String sql = "SELECT COUNT(*) AS n FROM tnt_entity_version WHERE tenant_id = :tenantId AND updated_at > :since"
                + (scoped ? " AND (scope_keys && CAST(:keys AS text[]) OR aggregate_type = ANY(CAST(:wide AS text[])))" : "");
        DatabaseClient.GenericExecuteSpec spec = databaseClient.sql(sql)
                .bind("tenantId", tenantId)
                .bind("since", since);
        if (scoped) {
            SyncViewer who = viewer == null ? SyncViewer.nobody() : viewer;
            spec = spec.bind("keys", who.keys().toArray(String[]::new))
                    .bind("wide", who.tenantWideTypes().toArray(String[]::new));
        }
        return spec.map((row, meta) -> row.get("n", Long.class)).one();
    }

    @Override
    public Flux<EntityVersionRecord> findWithoutScope(int limit) {
        return databaseClient.sql(SELECT_ROW + " WHERE scope_keys IS NULL ORDER BY updated_at, aggregate_id LIMIT :limit")
                .bind("limit", limit)
                .map((row, meta) -> toRecord(row))
                .all();
    }

    @Override
    public Mono<Void> updateScope(String tenantId, String aggregateType, String aggregateId, List<String> keys) {
        return databaseClient.sql("""
                        UPDATE tnt_entity_version SET scope_keys = CAST(:keys AS text[])
                        WHERE tenant_id = :tenantId AND aggregate_type = :type AND aggregate_id = :id
                        """)
                .bind("keys", keys.toArray(String[]::new))
                .bind("tenantId", tenantId)
                .bind("type", aggregateType)
                .bind("id", aggregateId)
                .then();
    }

    private static final String SELECT_ROW = """
            SELECT tenant_id, aggregate_type, aggregate_id, version, operation, payload_json, updated_at,
                   updated_by_user_id, scope_keys
            FROM tnt_entity_version""";

    private static EntityVersionRecord toRecord(io.r2dbc.spi.Readable row) {
        String[] keys = row.get("scope_keys", String[].class);
        Long version = row.get("version", Long.class);
        return new EntityVersionRecord(
                row.get("tenant_id", String.class), row.get("aggregate_type", String.class),
                row.get("aggregate_id", String.class), version == null ? 0L : version,
                DeltaOperation.valueOf(row.get("operation", String.class)), row.get("payload_json", String.class),
                row.get("updated_at", LocalDateTime.class), row.get("updated_by_user_id", String.class),
                keys == null ? null : List.of(keys), false);
    }

    @Override
    public Flux<EntityVersionRecord> findAllCurrentByType(String tenantId, String aggregateType) {
        return template.select(
                Query.query(Criteria.where("tenant_id").is(tenantId)
                        .and("aggregate_type").is(aggregateType)),
                EntityVersionEntity.class)
                .map(EntityVersionEntity::toDomain);
    }
}
