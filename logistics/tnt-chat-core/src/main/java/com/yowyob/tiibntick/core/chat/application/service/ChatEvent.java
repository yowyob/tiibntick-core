package com.yowyob.tiibntick.core.chat.application.service;

import java.time.Instant;
import java.util.UUID;

/**
 * Live event of a conversation. {@code type} is {@code message | read | typing | edited | removed | reaction |
 * pinned | closed | reopened}; only the fields relevant to the type are set.
 */
public record ChatEvent(String type, ChatMessageView message, UUID actorId, Instant readAt) {

    public static ChatEvent message(ChatMessageView m) {
        return new ChatEvent("message", m, m.senderId(), null);
    }

    public static ChatEvent read(UUID readerId, Instant at) {
        return new ChatEvent("read", null, readerId, at);
    }

    public static ChatEvent typing(UUID actorId) {
        return new ChatEvent("typing", null, actorId, null);
    }

    public static ChatEvent edited(ChatMessageView m) {
        return new ChatEvent("edited", m, m.senderId(), null);
    }

    public static ChatEvent removed(ChatMessageView m) {
        return new ChatEvent("removed", m, null, null);
    }

    public static ChatEvent reaction(ChatMessageView m, UUID actor) {
        return new ChatEvent("reaction", m, actor, null);
    }

    public static ChatEvent pinned(ChatMessageView m, UUID actor) {
        return new ChatEvent("pinned", m, actor, null);
    }

    public static ChatEvent closed(UUID by, Instant at) {
        return new ChatEvent("closed", null, by, at);
    }

    public static ChatEvent reopened(UUID by, Instant at) {
        return new ChatEvent("reopened", null, by, at);
    }
}
