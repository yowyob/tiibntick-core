package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.service.AdminAccountService;
import com.yowyob.tiibntick.core.gofreelancer.application.service.AdminBroadcastService;
import com.yowyob.tiibntick.core.chat.application.service.ChatModerationService;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.chat.NegotiationParticipationPolicy;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Logical deletion of profiles and broadcast messages for the platform administrators (spec 7.4 L3, L8). */
@RestController
@RequestMapping("/api/v1/admin/tnt-go-freelancer")
@Tag(name = "Go-Freelancer account administration", description = "TNT_ADMIN: delete a profile logically, broadcast")
@RequirePermission(resource = "gofp-admin", action = "manage")
public class AdminAccountController {

    public record BroadcastRequest(@Size(max = TntInputLimits.MEDIUM_TEXT) String audience, List<UUID> userIds, @Size(max = TntInputLimits.SHORT_TEXT) String kind, @Size(max = TntInputLimits.MEDIUM_TEXT) String title, @Size(max = TntInputLimits.LONG_TEXT) String message) {
    }

    private final AdminAccountService accounts;
    private final AdminBroadcastService broadcasts;

    private final ChatModerationService chats;

    public AdminAccountController(AdminAccountService accounts, AdminBroadcastService broadcasts,
                                  ChatModerationService chats) {
        this.accounts = accounts;
        this.broadcasts = broadcasts;
        this.chats = chats;
    }

    @Operation(summary = "Read a negotiation chat thread (audited)",
            description = "Reading is journaled and needs a reason (spec 7.4 L10).")
    @GetMapping("/chats/{announcementId}/{threadUserId}")
    public Mono<List<Map<String, Object>>> readChat(@PathVariable UUID announcementId, @PathVariable UUID threadUserId,
                                                    @RequestParam String reason,
                                                    @Parameter(hidden = true) @CurrentUser(required = false) TntSecurityContext ctx) {
        return chats.readThread(NegotiationParticipationPolicy.CONTEXT_TYPE, announcementId, threadUserId, adminId(ctx), reason);
    }

    @Operation(summary = "Remove a chat message",
            description = "The row stays, the text is replaced; the original text is kept in the immutable journal.")
    @DeleteMapping("/chat-messages/{id}")
    public Mono<Map<String, Object>> removeChatMessage(@PathVariable UUID id, @RequestParam String reason,
                                                       @Parameter(hidden = true) @CurrentUser(required = false) TntSecurityContext ctx) {
        return chats.removeMessage(id, adminId(ctx), reason);
    }

    @Operation(summary = "Delete a courier profile logically",
            description = "Revoked, inactive, personal data of the Go mirror anonymised; nothing is hard-deleted. "
                    + "409 while the courier has an unfinished delivery. The reason is mandatory and journaled.")
    @DeleteMapping("/freelancers/{id}")
    public Mono<Map<String, Object>> deleteFreelancer(@PathVariable UUID id, @RequestParam String reason,
                                                      @Parameter(hidden = true) @CurrentUser(required = false) TntSecurityContext ctx) {
        return accounts.deleteFreelancer(id, adminId(ctx), reason);
    }

    @Operation(summary = "Delete a client profile logically",
            description = "Same rules as for a courier; 409 while the client has an open delivery need.")
    @DeleteMapping("/clients/{id}")
    public Mono<Map<String, Object>> deleteClient(@PathVariable UUID id, @RequestParam String reason,
                                                  @Parameter(hidden = true) @CurrentUser(required = false) TntSecurityContext ctx) {
        return accounts.deleteClient(id, adminId(ctx), reason);
    }

    @Operation(summary = "Broadcast a message to couriers, clients, both or a list of users",
            description = "audience FREELANCERS | CLIENTS | ALL | USERS (with userIds); kind INFO | IMPORTANT | "
                    + "CRITICAL; at most 2000 recipients.")
    @PostMapping("/broadcast")
    public Mono<Map<String, Object>> broadcast(@Valid @RequestBody BroadcastRequest body,
                                               @Parameter(hidden = true) @CurrentUser(required = false) TntSecurityContext ctx) {
        return broadcasts.broadcast(body.audience(), body.userIds(), body.kind(), body.title(), body.message(),
                adminId(ctx));
    }

    private static UUID adminId(TntSecurityContext ctx) {
        return ctx == null ? null : ctx.userId();
    }
}
