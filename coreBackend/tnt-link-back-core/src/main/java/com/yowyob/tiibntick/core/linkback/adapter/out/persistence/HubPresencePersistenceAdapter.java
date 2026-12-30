package com.yowyob.tiibntick.core.linkback.adapter.out.persistence;

import com.yowyob.tiibntick.core.linkback.application.port.out.HubPresenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class HubPresencePersistenceAdapter implements HubPresenceRepository {

    private final DatabaseClient db;

    @Override
    public Mono<Void> enter(UUID tenantId, UUID hubId, UUID actorId, Instant at) {
        return db.sql("INSERT INTO tnt_link.hub_presence (tenant_id, hub_id, actor_id, entered_at) VALUES (:tenant, :hub, :actor, :at) "
                        + "ON CONFLICT (hub_id, actor_id) DO UPDATE SET entered_at = EXCLUDED.entered_at")
                .bind("tenant", tenantId).bind("hub", hubId).bind("actor", actorId).bind("at", at).then();
    }

    @Override
    public Mono<Void> leave(UUID hubId, UUID actorId) {
        return db.sql("DELETE FROM tnt_link.hub_presence WHERE hub_id = :hub AND actor_id = :actor")
                .bind("hub", hubId).bind("actor", actorId).then();
    }

    @Override
    public Flux<Presence> presentAt(UUID tenantId, UUID hubId) {
        return db.sql("SELECT hub_id, actor_id, entered_at FROM tnt_link.hub_presence WHERE tenant_id = :tenant AND hub_id = :hub "
                        + "ORDER BY entered_at DESC LIMIT 200")
                .bind("tenant", tenantId).bind("hub", hubId)
                .map((row, meta) -> new Presence(row.get("hub_id", UUID.class), row.get("actor_id", UUID.class),
                        row.get("entered_at", Instant.class))).all();
    }
}
