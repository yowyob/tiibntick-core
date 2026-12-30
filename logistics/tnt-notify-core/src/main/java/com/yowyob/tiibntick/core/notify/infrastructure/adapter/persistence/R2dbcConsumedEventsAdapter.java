package com.yowyob.tiibntick.core.notify.infrastructure.adapter.persistence;

import com.yowyob.tiibntick.core.notify.application.port.out.IConsumedEventsPort;
import java.util.UUID;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;

/** PostgreSQL record of the events already turned into a message ({@code notify_consumed_events}). */
public class R2dbcConsumedEventsAdapter implements IConsumedEventsPort {

    private final DatabaseClient db;

    public R2dbcConsumedEventsAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<Boolean> alreadyHandled(UUID eventId) {
        return db.sql("SELECT 1 FROM notify_consumed_events WHERE event_id = :id").bind("id", eventId)
                .fetch().first().map(row -> true).defaultIfEmpty(false);
    }

    @Override
    public Mono<Void> markHandled(UUID eventId, String topic) {
        return db.sql("INSERT INTO notify_consumed_events (event_id, topic) VALUES (:id, :topic) "
                        + "ON CONFLICT (event_id) DO NOTHING")
                .bind("id", eventId).bind("topic", topic).fetch().rowsUpdated().then();
    }
}
