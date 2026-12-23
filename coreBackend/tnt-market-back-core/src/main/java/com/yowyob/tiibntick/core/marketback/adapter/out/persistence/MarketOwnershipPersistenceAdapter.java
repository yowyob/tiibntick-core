package com.yowyob.tiibntick.core.marketback.adapter.out.persistence;

import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketOwnershipRepository;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** R2DBC adapter of {@code tnt_market.market_resource_owners}. */
@Component
public class MarketOwnershipPersistenceAdapter implements IMarketOwnershipRepository {

    private final DatabaseClient db;

    public MarketOwnershipPersistenceAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<Void> record(String resourceType, UUID resourceId, String tenantId, UUID userId, UUID organizationId) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("""
                INSERT INTO tnt_market.market_resource_owners
                    (resource_type, resource_id, tenant_id, owner_user_id, owner_organization_id)
                VALUES (:type, :id, :tenant, :user, :org)
                ON CONFLICT (resource_type, resource_id) DO NOTHING
                """)
                .bind("type", resourceType).bind("id", resourceId).bind("user", userId);
        spec = tenantId == null ? spec.bindNull("tenant", String.class) : spec.bind("tenant", tenantId);
        spec = organizationId == null ? spec.bindNull("org", UUID.class) : spec.bind("org", organizationId);
        return spec.fetch().rowsUpdated().then();
    }

    @Override
    public Mono<Owner> find(String resourceType, UUID resourceId) {
        return db.sql("""
                SELECT owner_user_id, owner_organization_id FROM tnt_market.market_resource_owners
                WHERE resource_type = :type AND resource_id = :id
                """)
                .bind("type", resourceType).bind("id", resourceId)
                .map((row, meta) -> new Owner(row.get("owner_user_id", UUID.class),
                        row.get("owner_organization_id", UUID.class)))
                .one();
    }

    @Override
    public Mono<Boolean> ownsAny(String resourceType, UUID userId) {
        return db.sql("""
                SELECT 1 AS x FROM tnt_market.market_resource_owners
                WHERE resource_type = :type AND owner_user_id = :user LIMIT 1
                """)
                .bind("type", resourceType).bind("user", userId)
                .map((row, meta) -> true).first().defaultIfEmpty(false);
    }
}
