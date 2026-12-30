package com.yowyob.tiibntick.bootstrap.bridge;

import com.yowyob.tiibntick.core.billing.wallet.application.port.out.ICourierAgencyPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Tells the wallet which agency a courier works for (D-367): the agency's own roster ({@code agency_hr.deliverers}),
 * owned by the agency workforce module that sits above the wallet. A courier absent from every roster, a suspended one
 * or a platform without the agency schema is independent: empty, so no agency share is taken.
 */
@Slf4j
@Component
public class CourierAgencyBridge implements ICourierAgencyPort {

    private final DatabaseClient db;

    public CourierAgencyBridge(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<UUID> agencyOf(UUID tenantId, UUID courierActorId) {
        return db.sql("SELECT agency_id FROM agency_hr.deliverers WHERE actor_id = :actor AND tenant_id = :tenant"
                        + " AND suspended_at IS NULL ORDER BY joined_at DESC LIMIT 1")
                .bind("actor", courierActorId).bind("tenant", tenantId)
                .map((r, m) -> r.get("agency_id", UUID.class)).one()
                .onErrorResume(e -> {
                    log.warn("AGENCY_OF_COURIER unreadable for {}: {}", courierActorId, e.toString());
                    return Mono.empty();
                });
    }
}
