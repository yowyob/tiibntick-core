package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.NegotiationMessageRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.NegotiationMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Moderation of the negotiation chats (spec 7.4 L10). Reading someone else's conversation is a sensitive act: it
 * needs a reason and is journaled. Removing a message keeps the row (who wrote, when) and replaces its text; the
 * original text is kept only in the immutable journal, as evidence.
 */
@Service
public class AdminChatModerationService {

    public static final String REMOVED_TEXT = "[message removed by moderation]";

    private final NegotiationMessageRepository messages;
    private IAdminActionRecorder journal;

    public AdminChatModerationService(NegotiationMessageRepository messages) {
        this.messages = messages;
    }

    @Autowired(required = false)
    public void setJournal(IAdminActionRecorder journal) {
        this.journal = journal;
    }

    public Mono<List<Map<String, Object>>> readThread(UUID announcementId, UUID threadUserId, UUID admin,
                                                      String reason) {
        return requireReason(reason).then(Mono.defer(() -> messages
                .findByAnnouncementIdAndThreadUserIdOrderByCreatedAtAsc(announcementId, threadUserId)
                .map(AdminChatModerationService::row).collectList()
                .flatMap(list -> record(admin, "CHAT_READ", "CHAT", announcementId + ":" + threadUserId, reason,
                        Map.of("messages", list.size())).thenReturn(list))));
    }

    public Mono<Map<String, Object>> removeMessage(UUID messageId, UUID admin, String reason) {
        return requireReason(reason).then(Mono.defer(() -> messages.findById(messageId)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "No message " + messageId)))
                .flatMap(m -> {
                    if (REMOVED_TEXT.equals(m.getContent())) {
                        return Mono.<Map<String, Object>>error(new ResponseStatusException(HttpStatus.CONFLICT,
                                "Message already removed"));
                    }
                    return messages.replaceContent(messageId, REMOVED_TEXT)
                            .then(record(admin, "CHAT_MESSAGE_REMOVE", "CHAT_MESSAGE", messageId.toString(), reason,
                                    Map.of("originalContent", String.valueOf(m.getContent()),
                                            "senderUserId", String.valueOf(m.getSenderUserId()))))
                            .thenReturn(Map.<String, Object>of("id", messageId, "removed", true));
                })));
    }

    private static Map<String, Object> row(NegotiationMessage m) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", m.getId());
        r.put("senderUserId", m.getSenderUserId());
        r.put("senderRole", m.getSenderRole());
        r.put("content", m.getContent());
        r.put("createdAt", m.getCreatedAt());
        r.put("readAt", m.getReadAt());
        return r;
    }

    private Mono<Void> record(UUID admin, String action, String type, String id, String reason,
                              Map<String, Object> details) {
        if (journal == null || admin == null) {
            return Mono.empty();
        }
        return journal.record(new IAdminActionRecorder.AdminAction(admin, action, type, id, null, reason, details));
    }

    private static Mono<Void> requireReason(String reason) {
        return reason == null || reason.isBlank()
                ? Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "A reason is mandatory"))
                : Mono.empty();
    }
}
