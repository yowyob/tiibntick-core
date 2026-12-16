package com.yowyob.tiibntick.core.chat.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * One message. A moderated message keeps its row (author, time) and carries {@link #REMOVED_TEXT} instead of its text.
 * {@code replyToId} points at the message it answers; {@code pinnedAt} is set while it is pinned to the conversation.
 */
public record Message(UUID id, UUID conversationId, UUID senderId, String senderRole, String content,
                      Instant createdAt, Instant readAt, Instant removedAt, MessageKind kind, UUID replyToId,
                      Instant editedAt, Instant pinnedAt) {

    public static final String REMOVED_TEXT = "[message removed by moderation]";
    public static final int MAX_LENGTH = 2000;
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
                replyToId, editedAt, pinnedAt);
    }

    public Message removed(Instant at) {
        return new Message(id, conversationId, senderId, senderRole, REMOVED_TEXT, createdAt, readAt, at, kind,
                replyToId, editedAt, pinnedAt);
    }
}
