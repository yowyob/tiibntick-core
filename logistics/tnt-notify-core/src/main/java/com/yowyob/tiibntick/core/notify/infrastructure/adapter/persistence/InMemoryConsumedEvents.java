package com.yowyob.tiibntick.core.notify.infrastructure.adapter.persistence;

import com.yowyob.tiibntick.core.notify.application.port.out.IConsumedEventsPort;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import reactor.core.publisher.Mono;

/**
 * Bounded memory of the events already handled, used when no database is wired (tests, degraded start). It is lost on
 * restart: the engine's own short de-duplication is then the only protection against a replay.
 */
public class InMemoryConsumedEvents implements IConsumedEventsPort {

    private static final int CAPACITY = 5_000;

    private final Set<UUID> handled = Collections.newSetFromMap(Collections.synchronizedMap(
            new LinkedHashMap<UUID, Boolean>() {
                @Override
                protected boolean removeEldestEntry(Map.Entry<UUID, Boolean> eldest) {
                    return size() > CAPACITY;
                }
            }));

    @Override
    public Mono<Boolean> alreadyHandled(UUID eventId) {
        return Mono.fromSupplier(() -> handled.contains(eventId));
    }

    @Override
    public Mono<Void> markHandled(UUID eventId, String topic) {
        return Mono.fromRunnable(() -> handled.add(eventId));
    }
}
