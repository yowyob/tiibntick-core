package com.yowyob.tiibntick.core.linkback.adapter.out.persistence;

import com.yowyob.tiibntick.core.linkback.application.port.out.NotificationReadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class NotificationReadPersistenceAdapter implements NotificationReadRepository {

    private final DatabaseClient db;

    @Override
    public Mono<Long> markRead(String tenantId, String recipientId, Collection<String> ids, Instant now) {
        return Flux.fromIterable(ids)
                .concatMap(id -> db.sql("INSERT INTO tnt_link.notification_reads (recipient_id, notification_id, tenant_id, read_at) "
                                + "VALUES (:recipient, :id, :tenant, :now) ON CONFLICT DO NOTHING")
                        .bind("recipient", recipientId).bind("id", id).bind("tenant", tenantId).bind("now", now)
                        .fetch().rowsUpdated())
                .reduce(0L, Long::sum);
    }

    @Override
    public Mono<Map<String, Instant>> readAt(String recipientId, Collection<String> ids) {
        if (ids.isEmpty()) {
            return Mono.just(Map.of());
        }
        return db.sql("SELECT notification_id, read_at FROM tnt_link.notification_reads "
                        + "WHERE recipient_id = :recipient AND notification_id IN (:ids)")
                .bind("recipient", recipientId).bind("ids", List.copyOf(ids))
                .map((row, meta) -> Map.entry(row.get("notification_id", String.class), row.get("read_at", Instant.class)))
                .all()
                .collect(HashMap<String, Instant>::new, (m, e) -> m.put(e.getKey(), e.getValue()))
                .map(m -> (Map<String, Instant>) m);
    }
}
