package com.yowyob.tiibntick.core.chat.domain.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * One message. A moderated message keeps its row (author, time) and carries {@link #REMOVED_TEXT} instead of its text.
 * {@code replyToId} points at the message it answers; {@code pinnedAt} is set while it is pinned to the conversation.
 * A {@link MessageKind#SYSTEM} message may carry a stable {@code systemCode} and its {@code systemParams}: the apps
 * translate those; {@code content} keeps a readable fallback sentence for the clients that do not.
 */
public record Message(UUID id, UUID conversationId, UUID senderId, String senderRole, String content,
                      Instant createdAt, Instant readAt, Instant removedAt, MessageKind kind, UUID replyToId,
                      Instant editedAt, Instant pinnedAt, String systemCode, Map<String, String> systemParams) {

    /** A message without a structured system code. */
    public Message(UUID id, UUID conversationId, UUID senderId, String senderRole, String content,
                   Instant createdAt, Instant readAt, Instant removedAt, MessageKind kind, UUID replyToId,
                   Instant editedAt, Instant pinnedAt) {
        this(id, conversationId, senderId, senderRole, content, createdAt, readAt, removedAt, kind, replyToId,
                editedAt, pinnedAt, null, Map.of());
    }

    public Message {
        systemParams = systemParams == null ? Map.of() : Map.copyOf(systemParams);
    }

    public static final String REMOVED_TEXT = "[message removed by moderation]";
    public static final int MAX_LENGTH = 2000;
    /** What every view, preview, notification and search shows for a {@link MessageKind#CODE} message (D-270). */
    public static final String CODE_MASK = "[code]";
    /** Author of the platform's own messages (no user behind them). */
    public static final UUID SYSTEM_SENDER = new UUID(0L, 0L);
    public static final String SYSTEM_ROLE = "SYSTEM";

    /** A plain text message. */
    public Message(UUID id, UUID conversationId, UUID senderId, String senderRole, String content, Instant createdAt,
                   Instant readAt, Instant removedAt) {
        this(id, conversationId, senderId, senderRole, content, createdAt, readAt, removedAt, MessageKind.TEXT, null,
                null, null);
    }

    public boolean isRemoved() {
        return removedAt != null;
    }

    public boolean isPinned() {
        return pinnedAt != null;
    }

    public Message withContent(String text, Instant editedAt) {
        return new Message(id, conversationId, senderId, senderRole, text, createdAt, readAt, removedAt, kind,
                replyToId, editedAt, pinnedAt, systemCode, systemParams);
    }

    public Message removed(Instant at) {
        return new Message(id, conversationId, senderId, senderRole, REMOVED_TEXT, createdAt, readAt, at, kind,
                replyToId, editedAt, pinnedAt, systemCode, systemParams);
    }

    public Message withPinnedAt(Instant at) {
        return new Message(id, conversationId, senderId, senderRole, content, createdAt, readAt, removedAt, kind,
                replyToId, editedAt, at, systemCode, systemParams);
    }

    public Message withReadAt(Instant at) {
        return new Message(id, conversationId, senderId, senderRole, content, createdAt, at, removedAt, kind,
                replyToId, editedAt, pinnedAt, systemCode, systemParams);
    }
}
