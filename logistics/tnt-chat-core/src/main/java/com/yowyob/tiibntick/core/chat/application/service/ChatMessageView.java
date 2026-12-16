package com.yowyob.tiibntick.core.chat.application.service;

import com.yowyob.tiibntick.core.chat.domain.model.Attachment;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A message as exposed to the API, with the author's display name, its files and its reactions. */
public record ChatMessageView(UUID id, String contextType, UUID contextId, UUID conversationId, UUID senderId,
                              String senderRole, String senderFirstName, String senderLastName, String content,
                              Instant createdAt, Instant readAt, boolean removed, String kind, UUID replyToId,
                              Instant editedAt, boolean pinned, List<Attachment> attachments,
                              Map<String, Long> reactions) {
}
