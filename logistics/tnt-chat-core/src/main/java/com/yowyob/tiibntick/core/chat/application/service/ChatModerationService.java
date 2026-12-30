package com.yowyob.tiibntick.core.chat.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatProviderPort;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatStore;
import com.yowyob.tiibntick.core.chat.domain.model.Conversation;
import com.yowyob.tiibntick.core.chat.domain.model.Message;
import com.yowyob.tiibntick.core.chat.domain.model.MessageReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Moderation of the chat (spec 7.4 L10). Reading someone else's conversation is a sensitive act: it needs a reason
 * and is journaled. Removing a message keeps the row (who wrote, when) and replaces its text; the original text is
 * kept only in the immutable journal, as evidence. Closing a conversation stops new messages; reopening restores them.
 */
public class ChatModerationService {

    private static final Logger log = LoggerFactory.getLogger(ChatModerationService.class);

    private final ChatStore store;
    private final ChatHub hub;
    private final ChatViews views;
    private final ChatProviderPort provider;
    private IAdminActionRecorder journal;

    public ChatModerationService(ChatStore store, ChatHub hub, ChatViews views, ChatProviderPort provider) {
        this.store = store;
        this.hub = hub;
        this.views = views;
        this.provider = provider;
    }

    public void setJournal(IAdminActionRecorder journal) {
        this.journal = journal;
    }

    /** The thread of a context (journaled read). An unknown thread reads as empty, as a conversation nobody started. */
    public Mono<List<Map<String, Object>>> readThread(String contextType, UUID contextId, UUID threadId, UUID admin,
                                                      String reason) {
        return requireReason(reason).then(Mono.defer(() -> store.find(contextType, contextId, threadId)
                .flatMap(conversation -> store.messages(conversation.id()).map(ChatModerationService::row)
                        .collectList())
                .defaultIfEmpty(List.of())
                .flatMap(list -> record(admin, "CHAT_READ", "CHAT", contextId + ":" + threadId, reason,
                        Map.of("messages", list.size())).thenReturn(list))));
    }

    /** Same, addressed by the conversation's own id. */
    public Mono<List<Map<String, Object>>> readConversation(UUID conversationId, UUID admin, String reason) {
        return requireReason(reason).then(Mono.defer(() -> store.findById(conversationId)
                .switchIfEmpty(notFound("conversation", conversationId))
                .flatMap(conversation -> readThread(conversation.contextType(), conversation.contextId(),
                        conversation.threadId(), admin, reason))));
    }

    public Mono<Map<String, Object>> removeMessage(UUID messageId, UUID admin, String reason) {
        return requireReason(reason).then(Mono.defer(() -> store.findMessage(messageId)
                .switchIfEmpty(notFound("message", messageId))
                .flatMap(m -> {
                    if (m.isRemoved()) {
                        return Mono.<Map<String, Object>>error(new ResponseStatusException(HttpStatus.CONFLICT,
                                "Message already removed"));
                    }
                    return store.markRemoved(messageId, admin, Instant.now())
                            .then(record(admin, "CHAT_MESSAGE_REMOVE", "CHAT_MESSAGE", messageId.toString(), reason,
                                    Map.of("originalContent", shown(m),
                                            "senderUserId", String.valueOf(m.senderId()))))
                            .then(announceRemoval(m))
                            .thenReturn(Map.<String, Object>of("id", messageId, "removed", true));
                })));
    }

    private Mono<Void> announceRemoval(Message original) {
        return store.findById(original.conversationId()).flatMap(conversation -> {
            Message gone = original.removed(Instant.now());
            return views.of(conversation, gone).doOnNext(v -> hub.publish(conversation.contextType(),
                            conversation.contextId(), conversation.threadId(), ChatEvent.removed(v)))
                    .then(provider.messageRemoved(conversation, gone));
        }).onErrorResume(e -> {
            log.warn("Chat removal broadcast failed: {}", e.toString());
            return Mono.empty();
        });
    }

    public Mono<Map<String, Object>> close(UUID conversationId, UUID admin, String reason) {
        return changeStatus(conversationId, admin, reason, false);
    }

    public Mono<Map<String, Object>> reopen(UUID conversationId, UUID admin, String reason) {
        return changeStatus(conversationId, admin, reason, true);
    }

    private Mono<Map<String, Object>> changeStatus(UUID conversationId, UUID admin, String reason, boolean open) {
        return requireReason(reason).then(Mono.defer(() -> store.findById(conversationId)
                .switchIfEmpty(notFound("conversation", conversationId))
                .flatMap(conversation -> {
                    if (conversation.isOpen() == open) {
                        return Mono.<Map<String, Object>>error(new ResponseStatusException(HttpStatus.CONFLICT,
                                open ? "Conversation is already open" : "Conversation is already closed"));
                    }
                    Instant now = Instant.now();
                    return store.setStatus(conversationId, open, now)
                            .then(record(admin, open ? "CHAT_REOPEN" : "CHAT_CLOSE", "CHAT_CONVERSATION",
                                    conversationId.toString(), reason, Map.of()))
                            .then(Mono.defer(() -> {
                                hub.publish(conversation.contextType(), conversation.contextId(),
                                        conversation.threadId(),
                                        open ? ChatEvent.reopened(admin, now) : ChatEvent.closed(admin, now));
                                Conversation updated = new Conversation(conversation.id(), conversation.contextType(),
                                        conversation.contextId(), conversation.threadId(),
                                        open ? com.yowyob.tiibntick.core.chat.domain.model.ConversationStatus.OPEN
                                                : com.yowyob.tiibntick.core.chat.domain.model.ConversationStatus.CLOSED,
                                        conversation.createdAt(), open ? null : now, conversation.lastMessageAt());
                                return (open ? provider.conversationReopened(updated)
                                        : provider.conversationClosed(updated)).onErrorResume(e -> Mono.empty());
                            }))
                            .thenReturn(Map.<String, Object>of("id", conversationId, "status",
                                    open ? "OPEN" : "CLOSED"));
                })));
    }

    /** Rules on a report: {@code removeMessage} also removes the reported message; otherwise the report is dismissed. */
    public Mono<Map<String, Object>> resolveReport(UUID reportId, UUID admin, String reason, boolean removeMessage) {
        return requireReason(reason).then(Mono.defer(() -> store.findReport(reportId)
                .flatMap(opt -> opt.<Mono<MessageReport>>map(Mono::just).orElseGet(() -> notFound("report", reportId)))
                .flatMap(report -> {
                    if (!MessageReport.OPEN.equals(report.status())) {
                        return Mono.<Map<String, Object>>error(new ResponseStatusException(HttpStatus.CONFLICT,
                                "Report already ruled on"));
                    }
                    String status = removeMessage ? MessageReport.RESOLVED : MessageReport.DISMISSED;
                    Mono<Void> removal = removeMessage
                            ? store.findMessage(report.messageId()).filter(m -> !m.isRemoved())
                                    .flatMap(m -> removeMessage(m.id(), admin, reason)).then()
                            : Mono.empty();
                    return removal.then(store.resolveReport(reportId, status, admin, reason, Instant.now()))
                            .then(record(admin, "CHAT_REPORT_RESOLVE", "CHAT_REPORT", reportId.toString(), reason,
                                    Map.of("outcome", status, "messageId", report.messageId().toString())))
                            .thenReturn(Map.<String, Object>of("id", reportId, "status", status));
                })));
    }

    /** What an administrator sees of a message: a code message is never shown, not even sealed (D-270). */
    private static String shown(Message m) {
        return m.kind() == com.yowyob.tiibntick.core.chat.domain.model.MessageKind.CODE
                ? Message.CODE_MASK : String.valueOf(m.content());
    }

    private static Map<String, Object> row(Message m) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", m.id());
        r.put("senderUserId", m.senderId());
        r.put("senderRole", m.senderRole());
        r.put("content", shown(m));
        r.put("createdAt", m.createdAt());
        r.put("readAt", m.readAt());
        r.put("removed", m.isRemoved());
        r.put("kind", m.kind().name());
        r.put("replyToId", m.replyToId());
        r.put("editedAt", m.editedAt());
        r.put("pinned", m.isPinned());
        return r;
    }

    private static <T> Mono<T> notFound(String what, UUID id) {
        return Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "No " + what + " " + id));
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
