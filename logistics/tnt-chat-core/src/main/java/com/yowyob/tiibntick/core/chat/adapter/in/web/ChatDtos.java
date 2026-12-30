package com.yowyob.tiibntick.core.chat.adapter.in.web;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.chat.application.service.ChatEvent;
import com.yowyob.tiibntick.core.chat.application.service.ChatMessageView;
import com.yowyob.tiibntick.core.chat.application.service.ChatThreadView;
import com.yowyob.tiibntick.core.chat.application.service.InboxItem;
import com.yowyob.tiibntick.core.chat.domain.model.Attachment;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The wire shapes of the generic chat routes. */
public final class ChatDtos {

    private ChatDtos() {
    }

    public record Sender(UUID id, String firstName, String lastName, String role) {
    }

    public record AttachmentResponse(UUID id, String fileRef, String fileName, String mimeType, long sizeBytes) {
        static AttachmentResponse of(Attachment a) {
            return new AttachmentResponse(a.id(), a.fileRef(), a.fileName(), a.mimeType(), a.sizeBytes());
        }
    }

    public record MessageResponse(UUID id, String contextType, UUID contextId, UUID conversationId, UUID senderId,
                                  String kind, String content, Instant createdAt, Instant readAt, boolean removed,
                                  UUID replyToId, Instant editedAt, boolean pinned,
                                  List<AttachmentResponse> attachments, Map<String, Long> reactions, Sender sender,
                                  String systemCode, Map<String, String> systemParams, String warning) {
        public static MessageResponse of(ChatMessageView m) {
            if (m == null) {
                return null;
            }
            return new MessageResponse(m.id(), m.contextType(), m.contextId(), m.conversationId(), m.senderId(),
                    m.kind(), m.content(), m.createdAt(), m.readAt(), m.removed(), m.replyToId(), m.editedAt(),
                    m.pinned(), m.attachments().stream().map(AttachmentResponse::of).toList(), m.reactions(),
                    new Sender(m.senderId(), m.senderFirstName() != null ? m.senderFirstName() : "",
                            m.senderLastName() != null ? m.senderLastName() : "", m.senderRole()),
                    m.systemCode(), m.systemParams(), m.warning());
        }
    }

    public record ThreadResponse(UUID with, UUID threadId, MessageResponse lastMessage, long unread) {
        public static ThreadResponse of(ChatThreadView t) {
            return new ThreadResponse(t.key(), t.threadId(), MessageResponse.of(t.lastMessage()), t.unread());
        }
    }

    public record InboxResponse(UUID conversationId, String contextType, UUID contextId, UUID threadId, String status,
                                Instant lastMessageAt, MessageResponse lastMessage, long unread) {
        public static InboxResponse of(InboxItem i) {
            return new InboxResponse(i.conversationId(), i.contextType(), i.contextId(), i.threadId(), i.status(),
                    i.lastMessageAt(), MessageResponse.of(i.lastMessage()), i.unread());
        }
    }

    public record EventResponse(String type, MessageResponse message, UUID actorId, Instant readAt) {
        public static EventResponse of(ChatEvent e) {
            return new EventResponse(e.type(), MessageResponse.of(e.message()), e.actorId(), e.readAt());
        }
    }

    public record AttachmentRequest(String fileRef, String fileName, String mimeType, long sizeBytes) {
    }

    /** The author and role come from the token, never from the body. */
    public record PostMessageRequest(@Size(max = TntInputLimits.LONG_TEXT) String content, UUID replyTo, List<AttachmentRequest> attachments) {
    }

    public record EditRequest(@Size(max = TntInputLimits.LONG_TEXT) String content) {
    }

    public record ReactionRequest(@Size(max = TntInputLimits.MEDIUM_TEXT) String emoji) {
    }

    public record ReactionResponse(boolean present) {
    }

    public record FlagRequest(boolean value) {
    }

    public record ReportRequest(@Size(max = TntInputLimits.LONG_TEXT) String reason) {
    }

    public record ReadResponse(long marked) {
    }

    public record CountResponse(long count) {
    }
}
