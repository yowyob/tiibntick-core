package com.yowyob.tiibntick.core.chat.application.service;

import java.util.UUID;

/** One conversation of a context, as listed to its participants. */
public record ChatThreadView(UUID key, UUID threadId, ChatMessageView lastMessage, long unread) {
}
