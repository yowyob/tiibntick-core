package com.yowyob.tiibntick.core.chat.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatAdminQueryPort;
import com.yowyob.tiibntick.core.chat.application.service.ChatModerationService;
import com.yowyob.tiibntick.common.admin.AdminPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Administration of the chat (TNT_ADMIN), every context. Lists carry {@code snake_case} keys and
 * {@code X-Total-Count}. Reading a conversation, removing a message, closing/reopening a conversation and ruling on
 * a report need a {@code reason} and are journaled (spec 4 bis, 7.4 L10).
 */
@RestController
@RequestMapping("/api/v1/admin/chat")
@Tag(name = "Chat administration", description = "TNT_ADMIN moderation of the platform chat")
public class ChatAdminController {

    private final ChatModerationService moderation;
    private final ChatAdminQueryPort query;

    public ChatAdminController(ChatModerationService moderation, ChatAdminQueryPort query) {
        this.moderation = moderation;
        this.query = query;
    }

    private static UUID admin(TntSecurityContext ctx) {
        return ctx == null ? null : ctx.userId();
    }

    @Operation(summary = "Counters of the whole chat (TNT_ADMIN)",
            description = "conversations, open/closed, messages, messages in the last 24 h, removed, open reports.")
    @GetMapping("/stats")
    @RequirePermission(resource = "chat-admin", action = "read")
    public Mono<Map<String, Object>> stats() {
        return query.stats();
    }

    @Operation(summary = "Conversations of every context (TNT_ADMIN)",
            description = "Filters: status (OPEN, CLOSED), contextType, contextId, userId (a participant); q searches "
                    + "the context id, the thread id and the participants' ids — never the message text. Most "
                    + "recently active first, 100 per page at most.")
    @GetMapping("/conversations")
    @RequirePermission(resource = "chat-admin", action = "read")
    public Mono<ResponseEntity<List<Map<String, Object>>>> conversations(
            @RequestParam(required = false) String q, @RequestParam(required = false) String status,
            @RequestParam(required = false) String contextType, @RequestParam(required = false) UUID contextId,
            @RequestParam(required = false) UUID userId, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return query.conversations(status, contextType, contextId, userId, q, page, size).map(AdminPage::toResponse);
    }

    @Operation(summary = "Read a conversation (audited)",
            description = "A reason is mandatory; the read is journaled with the number of messages seen.")
    @GetMapping("/conversations/{conversationId}/messages")
    @RequirePermission(resource = "chat-admin", action = "read")
    public Mono<List<Map<String, Object>>> read(@PathVariable UUID conversationId, @RequestParam String reason,
                                                @CurrentUser(required = false) TntSecurityContext ctx) {
        return moderation.readConversation(conversationId, admin(ctx), reason);
    }

    @Operation(summary = "Close a conversation", description = "Nobody can post until it is reopened. Reason mandatory.")
    @PostMapping("/conversations/{conversationId}/close")
    @RequirePermission(resource = "chat-admin", action = "manage")
    public Mono<Map<String, Object>> close(@PathVariable UUID conversationId, @RequestParam String reason,
                                           @CurrentUser(required = false) TntSecurityContext ctx) {
        return moderation.close(conversationId, admin(ctx), reason);
    }

    @Operation(summary = "Reopen a conversation", description = "Reason mandatory.")
    @PostMapping("/conversations/{conversationId}/reopen")
    @RequirePermission(resource = "chat-admin", action = "manage")
    public Mono<Map<String, Object>> reopen(@PathVariable UUID conversationId, @RequestParam String reason,
                                            @CurrentUser(required = false) TntSecurityContext ctx) {
        return moderation.reopen(conversationId, admin(ctx), reason);
    }

    @Operation(summary = "Remove a message",
            description = "The row stays, the text is replaced; the original text is kept in the immutable journal.")
    @DeleteMapping("/messages/{messageId}")
    @RequirePermission(resource = "chat-admin", action = "manage")
    public Mono<Map<String, Object>> removeMessage(@PathVariable UUID messageId, @RequestParam String reason,
                                                   @CurrentUser(required = false) TntSecurityContext ctx) {
        return moderation.removeMessage(messageId, admin(ctx), reason);
    }

    @Operation(summary = "Reports of messages (TNT_ADMIN)",
            description = "Filters: status (OPEN, RESOLVED, DISMISSED), reporterId; q searches the reason and the "
                    + "message id. Open reports first.")
    @GetMapping("/reports")
    @RequirePermission(resource = "chat-admin", action = "read")
    public Mono<ResponseEntity<List<Map<String, Object>>>> reports(
            @RequestParam(required = false) String q, @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID reporterId, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return query.reports(status, reporterId, q, page, size).map(AdminPage::toResponse);
    }

    @Operation(summary = "Rule on a report",
            description = "removeMessage=true removes the reported message and marks the report RESOLVED; false "
                    + "dismisses it. Reason mandatory, journaled.")
    @PostMapping("/reports/{reportId}/resolve")
    @RequirePermission(resource = "chat-admin", action = "manage")
    public Mono<Map<String, Object>> resolve(@PathVariable UUID reportId, @RequestParam boolean removeMessage,
                                             @RequestParam String reason,
                                             @CurrentUser(required = false) TntSecurityContext ctx) {
        return moderation.resolveReport(reportId, admin(ctx), reason, removeMessage);
    }
}
