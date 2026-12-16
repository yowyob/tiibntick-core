package com.yowyob.tiibntick.core.chat.application.service;

import java.time.Instant;
import java.util.UUID;

/** A conversation of a user's inbox. */
public record InboxItem(UUID conversationId, String contextType, UUID contextId, UUID threadId, String status,
                        Instant lastMessageAt, ChatMessageView lastMessage, long unread) {
}
