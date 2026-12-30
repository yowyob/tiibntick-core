package com.yowyob.tiibntick.core.notify.adapter.in.web;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.kernel.i18n.domain.enums.SupportedLanguage;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.notify.application.port.in.IManageNotificationPreferencesUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.IManageNotificationProvidersUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.IManageNotificationRemindersUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.IManageNotificationTemplatesUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.ISearchNotificationsUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.ISendNotificationUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.IViewKernelDeliveriesUseCase;
import com.yowyob.tiibntick.core.notify.domain.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.notify.domain.enums.NotificationChannel;
import com.yowyob.tiibntick.core.notify.domain.enums.NotificationPriority;
import com.yowyob.tiibntick.core.notify.domain.model.Notification;
import com.yowyob.tiibntick.core.notify.domain.model.NotificationDeliveryRecord;
import com.yowyob.tiibntick.core.notify.domain.model.NotificationPreference;
import com.yowyob.tiibntick.core.notify.domain.model.NotificationProviderConfig;
import com.yowyob.tiibntick.core.notify.domain.model.NotificationReminder;
import com.yowyob.tiibntick.core.notify.domain.model.NotificationTemplateConfig;
import com.yowyob.tiibntick.core.notify.domain.vo.NotificationModel;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;

/**
 * REST controller for notification management.
 *
 * <p>Exposes endpoints for:
 * <ul>
 *   <li>Sending notifications across any supported channel (push, SMS, WhatsApp, email, in-app)</li>
 *   <li>Querying notification history for a recipient</li>
 *   <li>Managing per-user notification preferences and channel opt-in/opt-out</li>
 * </ul>
 *
 * <p>URL prefix: {@code /api/v1/notifications}
 *
 * <p>Endpoints that delegate to the Kernel notification engine (send,
 * preferences, providers, templates, reminders, kernel-deliveries) require
 * {@code X-Tenant-Id} — the Kernel's gateway rejects those calls without it
 * ({@code TENANT_CONTEXT_REQUIRED} / {@code ORGANIZATION_CONTEXT_REQUIRED}),
 * mirroring the {@code X-Tenant-Id}/{@code X-Organization-Id} convention
 * already used by other TiiBnTick controllers (e.g. {@code ProductController}).
 *
 * @author MANFOUO Braun
 */
@Tag(name = "Notification Management", description = "Send, query and configure notifications")
@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class NotificationController {

    private final ISendNotificationUseCase sendNotificationUseCase;
    private final ISearchNotificationsUseCase searchNotificationsUseCase;
    private final IManageNotificationPreferencesUseCase managePreferencesUseCase;
    private final IManageNotificationProvidersUseCase manageProvidersUseCase;
    private final IManageNotificationTemplatesUseCase manageTemplatesUseCase;
    private final IManageNotificationRemindersUseCase manageRemindersUseCase;
    private final IViewKernelDeliveriesUseCase viewKernelDeliveriesUseCase;

    // ─── Send ──────────────────────────────────────────────────────────────────

    @Operation(
            summary = "Send a notification to a recipient via a specific channel",
            description = "Hands the notification to the Kernel notification engine, which renders its template and delivers it. "
                    + "Supported channels: PUSH_FCM, SMS_LOCAL, WHATSAPP, EMAIL, IN_APP_WEBSOCKET")
    @PostMapping("/send")
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(resource = "notification", action = "send")
    public Mono<Notification> send(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationId,
            @Valid @RequestBody SendNotificationRequest request) {
        NotificationModel model = new NotificationModel(
                request.templateKey(),
                request.targetLanguage() != null ? request.targetLanguage() : SupportedLanguage.FR_CM.getTag(),
                request.parameters() != null ? request.parameters() : Map.of(),
                request.priority() != null
                        ? NotificationPriority.valueOf(request.priority())
                        : NotificationPriority.NORMAL);

        return sendNotificationUseCase.send(
                currentUser.tenantId().toString(),
                organizationId != null ? organizationId.toString() : null,
                request.recipientId(),
                request.targetDestination(),
                model,
                NotificationChannel.valueOf(request.channel()));
    }

    // ─── Query ─────────────────────────────────────────────────────────────────
    // The history lives in the Kernel delivery log, so every query is scoped to the caller's tenant
    // (and organization, from the optional X-Organization-Id header or the configured default).

    @Operation(summary = "Get a single notification by ID")
    @GetMapping("/{notificationId}")
    @RequirePermission(resource = "notification", action = "support")
    public Mono<Notification> getById(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationId,
            @PathVariable String notificationId) {
        return searchNotificationsUseCase.findById(currentUser.tenantId().toString(), orgOrNull(organizationId),
                notificationId);
    }

    @Operation(summary = "List all notifications for a recipient")
    @GetMapping("/recipient/{recipientId}")
    @RequirePermission(resource = "notification", action = "read")
    public Flux<Notification> listByRecipient(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationId,
            @PathVariable String recipientId) {
        return RecipientAccessGuard.check(currentUser, recipientId)
                .thenMany(Flux.defer(() -> searchNotificationsUseCase.findByRecipientId(
                        currentUser.tenantId().toString(), orgOrNull(organizationId), recipientId)));
    }

    @Operation(summary = "List pending (unread) notifications for a recipient")
    @GetMapping("/recipient/{recipientId}/pending")
    @RequirePermission(resource = "notification", action = "read")
    public Flux<Notification> listPending(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationId,
            @PathVariable String recipientId) {
        return RecipientAccessGuard.check(currentUser, recipientId)
                .thenMany(Flux.defer(() -> searchNotificationsUseCase.findPendingByRecipient(
                        currentUser.tenantId().toString(), orgOrNull(organizationId), recipientId)));
    }

    @Operation(summary = "List notifications filtered by delivery status")
    @GetMapping("/by-status/{status}")
    @RequirePermission(resource = "notification", action = "support")
    public Flux<Notification> listByStatus(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationId,
            @PathVariable String status) {
        return searchNotificationsUseCase.findByStatus(currentUser.tenantId().toString(), orgOrNull(organizationId),
                DeliveryStatus.valueOf(status));
    }

    // ─── Preferences ───────────────────────────────────────────────────────────

    @Operation(summary = "Get notification preferences for a user")
    @GetMapping("/preferences/{userId}")
    @RequirePermission(resource = "notification", action = "read")
    public Mono<NotificationPreference> getPreferences(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationId,
            @PathVariable String userId) {
        return RecipientAccessGuard.check(currentUser, userId).then(Mono.defer(() ->
                managePreferencesUseCase.getPreferences(currentUser.tenantId().toString(), orgOrNull(organizationId), userId)));
    }

    @Operation(summary = "Save or update notification preferences for a user")
    @PutMapping("/preferences/{userId}")
    @RequirePermission(resource = "notification", action = "preferences")
    public Mono<NotificationPreference> savePreferences(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationId,
            @PathVariable String userId,
            @Valid @RequestBody UpdatePreferencesRequest body) {
        NotificationPreference pref = new NotificationPreference(
                userId,
                currentUser.tenantId().toString(),
                orgOrNull(organizationId),
                body.activeChannels() != null ? body.activeChannels() : java.util.Set.of(),
                body.preferredLanguage(),
                body.notificationsEnabled() != null ? body.notificationsEnabled() : true);
        return RecipientAccessGuard.check(currentUser, userId)
                .then(Mono.defer(() -> managePreferencesUseCase.savePreferences(pref)));
    }

    public record UpdatePreferencesRequest(
            java.util.Set<NotificationChannel> activeChannels,
            @Size(max = TntInputLimits.SHORT_TEXT) String preferredLanguage,
            Boolean notificationsEnabled) {}

    @Operation(summary = "Disable a notification channel for a user")
    @PostMapping("/preferences/{userId}/disable/{channel}")
    @RequirePermission(resource = "notification", action = "preferences")
    public Mono<NotificationPreference> disableChannel(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationId,
            @PathVariable String userId,
            @PathVariable String channel) {
        return RecipientAccessGuard.check(currentUser, userId).then(Mono.defer(() ->
                managePreferencesUseCase.disableChannel(currentUser.tenantId().toString(), orgOrNull(organizationId), userId,
                        NotificationChannel.valueOf(channel))));
    }

    @Operation(summary = "Enable a notification channel for a user")
    @PostMapping("/preferences/{userId}/enable/{channel}")
    @RequirePermission(resource = "notification", action = "preferences")
    public Mono<NotificationPreference> enableChannel(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationId,
            @PathVariable String userId,
            @PathVariable String channel) {
        return RecipientAccessGuard.check(currentUser, userId).then(Mono.defer(() ->
                managePreferencesUseCase.enableChannel(currentUser.tenantId().toString(), orgOrNull(organizationId), userId,
                        NotificationChannel.valueOf(channel))));
    }

    @Operation(summary = "Change the preferred notification language for a user")
    @PatchMapping("/preferences/{userId}/language")
    @RequirePermission(resource = "notification", action = "preferences")
    public Mono<NotificationPreference> changeLanguage(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationId,
            @PathVariable String userId,
            @RequestParam String localeTag) {
        return RecipientAccessGuard.check(currentUser, userId).then(Mono.defer(() ->
                managePreferencesUseCase.changeLanguage(currentUser.tenantId().toString(), orgOrNull(organizationId), userId,
                        localeTag)));
    }

    // ─── Kernel notification engine administration ─────────────────────────────
    // Manages the Kernel's (RT-comops) own delivery infrastructure — physical
    // providers (SMTP/Twilio/Meta/Firebase), reusable templates, and scheduled
    // reminders — plus raw visibility into what the Kernel actually attempted.

    @Operation(summary = "List physical delivery providers configured on the Kernel notification engine")
    @GetMapping("/providers")
    @RequirePermission(resource = "notify-admin", action = "read")
    public Flux<NotificationProviderConfig> listProviders(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationId) {
        return manageProvidersUseCase.listProviders(currentUser.tenantId().toString(), orgOrNull(organizationId));
    }

    @Operation(summary = "Configure a physical delivery provider on the Kernel notification engine")
    @PostMapping("/providers")
    @RequirePermission(resource = "notify-admin", action = "manage")
    public Mono<NotificationProviderConfig> saveProvider(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationId,
            @Valid @RequestBody NotificationProviderConfig config) {
        return manageProvidersUseCase.saveProvider(currentUser.tenantId().toString(), orgOrNull(organizationId), config);
    }

    @Operation(summary = "List message templates registered on the Kernel notification engine")
    @GetMapping("/templates")
    @RequirePermission(resource = "notify-admin", action = "read")
    public Flux<NotificationTemplateConfig> listTemplates(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationId) {
        return manageTemplatesUseCase.listTemplates(currentUser.tenantId().toString(), orgOrNull(organizationId));
    }

    @Operation(summary = "Register or update a message template on the Kernel notification engine")
    @PostMapping("/templates")
    @RequirePermission(resource = "notify-admin", action = "manage")
    public Mono<NotificationTemplateConfig> saveTemplate(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationId,
            @Valid @RequestBody NotificationTemplateConfig config) {
        return manageTemplatesUseCase.saveTemplate(currentUser.tenantId().toString(), orgOrNull(organizationId), config);
    }

    @Operation(summary = "List reminders scheduled on the Kernel notification engine")
    @GetMapping("/reminders")
    @RequirePermission(resource = "notification", action = "support")
    public Flux<NotificationReminder> listReminders(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationId) {
        return manageRemindersUseCase.listReminders(currentUser.tenantId().toString(), orgOrNull(organizationId));
    }

    @Operation(summary = "Schedule a future notification on the Kernel notification engine")
    @PostMapping("/reminders")
    @RequirePermission(resource = "notification", action = "support")
    public Mono<NotificationReminder> scheduleReminder(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationId,
            @Valid @RequestBody NotificationReminder reminder) {
        return manageRemindersUseCase.scheduleReminder(currentUser.tenantId().toString(), orgOrNull(organizationId), reminder);
    }

    @Operation(summary = "List raw delivery records tracked by the Kernel notification engine (troubleshooting)")
    @GetMapping("/kernel-deliveries")
    @RequirePermission(resource = "notify-admin", action = "read")
    public Flux<NotificationDeliveryRecord> listKernelDeliveries(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestHeader(value = "X-Organization-Id", required = false) UUID organizationId) {
        return viewKernelDeliveriesUseCase.listKernelDeliveries(currentUser.tenantId().toString(), orgOrNull(organizationId));
    }

    private static String orgOrNull(UUID organizationId) {
        return organizationId != null ? organizationId.toString() : null;
    }

    // ─── Request DTO ───────────────────────────────────────────────────────────

    /**
     * Request body for sending a notification.
     *
     * @param recipientId       Actor ID of the recipient
     * @param targetDestination Physical destination (phone number, FCM token, email)
     * @param channel           Channel name — one of: PUSH_FCM, SMS_LOCAL, WHATSAPP, EMAIL, IN_APP_WEBSOCKET
     * @param templateKey       i18n message template key (registered in yow-i18n-kernel)
     * @param targetLanguage    BCP 47 language tag (e.g. "fr", "en"). Defaults to "fr" when null.
     * @param parameters        Template variable substitutions
     * @param priority          NORMAL | HIGH | CRITICAL. Defaults to NORMAL when null.
     */
    public record SendNotificationRequest(
            @Size(max = TntInputLimits.SHORT_TEXT) @NotBlank String recipientId,
            @Size(max = TntInputLimits.MEDIUM_TEXT) @NotBlank String targetDestination,
            @Size(max = TntInputLimits.SHORT_TEXT) @NotBlank String channel,
            @Size(max = TntInputLimits.MEDIUM_TEXT) @NotBlank String templateKey,
            @Size(max = TntInputLimits.SHORT_TEXT) String targetLanguage,
            Map<String, Object> parameters,
            @Size(max = TntInputLimits.SHORT_TEXT) String priority
    ) {}
}
