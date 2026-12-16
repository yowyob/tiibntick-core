package com.yowyob.tiibntick.core.chat.domain.model;

import java.util.UUID;

/**
 * A conversation of a context as the caller addresses it: {@code key} is the value to pass as {@code with} to reach
 * it (for a negotiation, the delivery person), {@code threadId} the thread it is stored under.
 */
public record ThreadRef(UUID key, UUID threadId) {
}
