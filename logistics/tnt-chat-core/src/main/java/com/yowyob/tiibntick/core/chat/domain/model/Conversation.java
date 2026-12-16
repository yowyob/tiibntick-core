package com.yowyob.tiibntick.core.chat.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * One conversation: a thread inside a business context. {@code contextType} names the kind of context (e.g.
 * {@code NEGOTIATION}), {@code contextId} is its identifier (an announcement, a delivery…), {@code threadId} tells the
 * conversations of one context apart (the delivery person a negotiation is with). The module knows nothing else
 * about the context: who may take part is decided by the product's {@code ChatParticipationPolicy}.
 */
public record Conversation(UUID id, String contextType, UUID contextId, UUID threadId, ConversationStatus status,
                           Instant createdAt, Instant closedAt, Instant lastMessageAt) {

    public boolean isOpen() {
        return status == ConversationStatus.OPEN;
    }
}
