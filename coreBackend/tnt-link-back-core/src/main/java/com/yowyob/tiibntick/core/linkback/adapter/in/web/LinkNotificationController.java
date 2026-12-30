package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.LinkNotificationResponse;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.response.LinkNotificationResponseMapper;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryLinkNotificationsUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import reactor.core.publisher.Mono;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * Generic Link business API for the current user's own notifications — the single
 * entry point the Link BFF calls instead of reaching tnt-notify-core directly.
 *
 * <p>The recipient is always resolved from the authenticated identity ({@code @CurrentUser}),
 * never accepted as a request parameter — a caller can only ever read their own notifications.
 *
 * @author Dilane PAFE
 */
@Tag(name = "Link Notifications", description = "Notification inbox for the current Link user")
@RestController
@RequestMapping("/api/v1/platform/link/notifications")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class LinkNotificationController {

    private final QueryLinkNotificationsUseCase queryLinkNotificationsUseCase;
    private final com.yowyob.tiibntick.core.linkback.application.port.in.ManageNotificationReceiptsUseCase receipts;

    @Operation(summary = "List all notifications for the current user")
    @GetMapping("/me")
    public Flux<LinkNotificationResponse> myNotifications(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return receipts.inbox(currentUser.tenantId().toString(), resolveRecipientId(currentUser), false)
                .map(LinkNotificationResponseMapper::toResponse);
    }

    @Operation(summary = "List pending (unread) notifications for the current user")
    @GetMapping("/me/pending")
    public Flux<LinkNotificationResponse> myPendingNotifications(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return queryLinkNotificationsUseCase.pendingForRecipient(currentUser.tenantId().toString(),
                resolveRecipientId(currentUser))
                .map(LinkNotificationResponseMapper::toResponse);
    }

    @Operation(summary = "List the notifications the current user has not opened yet")
    @GetMapping("/me/unread")
    public Flux<LinkNotificationResponse> myUnread(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return receipts.inbox(currentUser.tenantId().toString(), resolveRecipientId(currentUser), true)
                .map(LinkNotificationResponseMapper::toResponse);
    }

    @Operation(summary = "How many notifications the current user has not opened yet")
    @GetMapping("/me/unread-count")
    public Mono<java.util.Map<String, Long>> myUnreadCount(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return receipts.unreadCount(currentUser.tenantId().toString(), resolveRecipientId(currentUser))
                .map(n -> java.util.Map.of("unread", n));
    }

    @Operation(summary = "Mark one of the current user's notifications as read")
    @PostMapping("/{notificationId}/read")
    public Mono<LinkNotificationResponse> markRead(
            @PathVariable String notificationId,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return receipts.markRead(currentUser.tenantId().toString(), resolveRecipientId(currentUser), notificationId)
                .map(LinkNotificationResponseMapper::toResponse);
    }

    @Operation(summary = "Mark notifications as read: the ids given, or every unread one when none is given")
    @PostMapping("/me/read")
    public Mono<java.util.Map<String, Long>> markManyRead(
            @Valid @RequestBody(required = false) com.yowyob.tiibntick.core.linkback.adapter.in.web.request.MarkReadRequest request,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        String tenant = currentUser.tenantId().toString();
        String recipient = resolveRecipientId(currentUser);
        Mono<Long> done = request == null || request.ids() == null || request.ids().isEmpty()
                ? receipts.markAllRead(tenant, recipient)
                : receipts.markManyRead(tenant, recipient, request.ids());
        return done.map(n -> java.util.Map.of("marked", n));
    }

    private String resolveRecipientId(TntUserIdentity currentUser) {
        return (currentUser.userId()).toString();
    }
}
