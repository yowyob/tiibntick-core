package com.yowyob.tiibntick.core.notify.application.service;

import java.util.concurrent.ConcurrentHashMap;

/**
 * A short memory of what was just sent, to send the same message to the same person once: a Kafka redelivery, two
 * events for one fact, a retry. Bounded (expired entries are dropped when it grows) and per instance: it saves the
 * calls to the Kernel, it is not a delivery guarantee.
 */
final class RecentMessages {

    private static final int PURGE_ABOVE = 5_000;

    private final long ttlMillis;
    private final ConcurrentHashMap<String, Long> seen = new ConcurrentHashMap<>();

    RecentMessages(long ttlSeconds) {
        this.ttlMillis = Math.max(0, ttlSeconds) * 1000;
    }

    /** @return {@code true} the first time a key is offered within the window, {@code false} for a repeat. */
    boolean firstTime(String key, long nowMillis) {
        if (ttlMillis == 0) {
            return true;
        }
        if (seen.size() > PURGE_ABOVE) {
            seen.values().removeIf(at -> nowMillis - at >= ttlMillis);
        }
        boolean[] first = {false};
        seen.compute(key, (k, at) -> {
            if (at == null || nowMillis - at >= ttlMillis) {
                first[0] = true;
                return nowMillis;
            }
            return at;
        });
        return first[0];
    }
}
