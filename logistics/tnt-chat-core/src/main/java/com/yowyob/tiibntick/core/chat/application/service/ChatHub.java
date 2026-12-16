package com.yowyob.tiibntick.core.chat.application.service;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Live fan-out of a conversation's events to whoever has it open. Held in memory: it serves the instance the
 * subscribers are connected to; clients also resynchronise from the stored conversation when they (re)connect, so an
 * event missed on another instance is not lost. Keyed by (context, thread), not by conversation id, so a stream can be
 * opened before the first message creates the conversation.
 */
public class ChatHub {

    private final ConcurrentHashMap<String, Sinks.Many<ChatEvent>> rooms = new ConcurrentHashMap<>();

    static String key(String contextType, UUID contextId, UUID threadId) {
        return contextType + ":" + contextId + ":" + threadId;
    }

    public void publish(String contextType, UUID contextId, UUID threadId, ChatEvent event) {
        Sinks.Many<ChatEvent> sink = rooms.get(key(contextType, contextId, threadId));
        if (sink != null) {
            sink.emitNext(event, Sinks.EmitFailureHandler.busyLooping(Duration.ofMillis(50)));
        }
    }

    public Flux<ChatEvent> subscribe(String contextType, UUID contextId, UUID threadId) {
        String k = key(contextType, contextId, threadId);
        return Flux.defer(() -> rooms.computeIfAbsent(k, x -> Sinks.many().multicast().directBestEffort()).asFlux())
                .doFinally(signal -> rooms.computeIfPresent(k,
                        (x, sink) -> sink.currentSubscriberCount() == 0 ? null : sink));
    }

    /** Number of conversations currently open somewhere (observability and tests). */
    public int openRooms() {
        return rooms.size();
    }
}
