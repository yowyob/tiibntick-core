package com.yowyob.tiibntick.core.chat.application.service;

import com.yowyob.tiibntick.core.chat.domain.model.Attachment;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A message as exposed to the API, with the author's display name, its files and its reactions. {@code systemCode} and
 * {@code systemParams} are set on structured platform messages (the apps translate them); {@code content} always keeps a
 * readable sentence. {@code warning} is only ever set on the answer to a post: the filter changed the text
 * (e.g. {@code CONTENT_MASKED}), the author is told, the others never see it.
 */
public record ChatMessageView(UUID id, String contextType, UUID contextId, UUID conversationId, UUID senderId,
                              String senderRole, String senderFirstName, String senderLastName, String content,
                              Instant createdAt, Instant readAt, boolean removed, String kind, UUID replyToId,
                              Instant editedAt, boolean pinned, List<Attachment> attachments,
                              Map<String, Long> reactions, String systemCode, Map<String, String> systemParams,
                              String warning) {

    /** A message without a warning. */
    public ChatMessageView(UUID id, String contextType, UUID contextId, UUID conversationId, UUID senderId,
                           String senderRole, String senderFirstName, String senderLastName, String content,
                           Instant createdAt, Instant readAt, boolean removed, String kind, UUID replyToId,
                           Instant editedAt, boolean pinned, List<Attachment> attachments,
                           Map<String, Long> reactions, String systemCode, Map<String, String> systemParams) {
        this(id, contextType, contextId, conversationId, senderId, senderRole, senderFirstName, senderLastName,
                content, createdAt, readAt, removed, kind, replyToId, editedAt, pinned, attachments, reactions,
                systemCode, systemParams, null);
    }

    /** The same message with a warning for its author only (set on the answer to the post, never broadcast). */
    public ChatMessageView withWarning(String code) {
        return new ChatMessageView(id, contextType, contextId, conversationId, senderId, senderRole, senderFirstName,
                senderLastName, content, createdAt, readAt, removed, kind, replyToId, editedAt, pinned, attachments,
                reactions, systemCode, systemParams, code);
    }

    /** A message without a structured system code. */
    public ChatMessageView(UUID id, String contextType, UUID contextId, UUID conversationId, UUID senderId,
                           String senderRole, String senderFirstName, String senderLastName, String content,
                           Instant createdAt, Instant readAt, boolean removed, String kind, UUID replyToId,
                           Instant editedAt, boolean pinned, List<Attachment> attachments,
                           Map<String, Long> reactions) {
        this(id, contextType, contextId, conversationId, senderId, senderRole, senderFirstName, senderLastName,
                content, createdAt, readAt, removed, kind, replyToId, editedAt, pinned, attachments, reactions, null,
                Map.of());
    }
}
