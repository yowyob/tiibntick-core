package com.yowyob.tiibntick.core.gofreelancer.adapter.out.notification;

import com.yowyob.kernel.i18n.domain.enums.SupportedLanguage;
import com.yowyob.tiibntick.core.gofreelancer.application.service.TenantContextHolder;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpNotificationTemplates;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.PushNotificationPort;
import com.yowyob.tiibntick.core.notify.application.port.in.ISendNotificationUseCase;
import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import com.yowyob.tiibntick.core.notify.domain.enums.NotificationChannel;
import com.yowyob.tiibntick.core.notify.domain.enums.NotificationPriority;
import com.yowyob.tiibntick.core.notify.domain.vo.NotificationModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;

/**
 * Push notification adapter — delegates to tnt-notify-core (in-app WebSocket + FCM via Kernel).
 * Replaces the former log-only {@code PushNotificationAdapter}.
 *
 * @author MANFOUO BRAUN
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GofpNotifyPushAdapter implements PushNotificationPort {

    private static final String FR = SupportedLanguage.FR_CM.getTag();

    private final ISendNotificationUseCase sendNotificationUseCase;
    private final NotifyProperties notifyProperties;

    /** The multi-channel notifier of tnt-notify-core; without it the in-app + push pair below is used. */
    private com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase notifier;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setNotifier(com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase notifier) {
        this.notifier = notifier;
    }

    /** Phone numbers of the users the Go module knows (the Kernel gives no way to read another person's phone). */
    private com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository users;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setUsers(com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository users) {
        this.users = users;
    }

    /** Label of the Kernel inbox application the Go notifications belong to. */
    static final String INBOX_APPLICATION = "tiibntick-go";

    @Override
    public Mono<Void> sendPushNotification(UUID userId, String title, String message) {
        return sendPushNotification(null, userId, title, message);
    }

    @Override
    public Mono<Void> sendPushNotification(UUID tenant, UUID userId, String title, String message) {
        String recipientId = userId.toString();
        NotificationModel inAppModel = new NotificationModel(
                GofpNotificationTemplates.MESSAGE, FR,
                Map.of("title", title, "body", message),
                NotificationPriority.NORMAL);
        NotificationModel pushModel = new NotificationModel(
                GofpNotificationTemplates.MESSAGE, FR,
                Map.of("title", title, "body", message),
                NotificationPriority.HIGH);

        String tenantId = tenant != null ? tenant.toString() : defaultTenantId();

        Mono<Void> inApp = sendNotificationUseCase
                .send(tenantId, null, recipientId, recipientId, inAppModel, NotificationChannel.IN_APP_WEBSOCKET)
                .onErrorResume(e -> {
                    log.warn("In-app notification failed for {}: {}", userId, e.getMessage());
                    return Mono.empty();
                })
                .then();

        Mono<Void> push = sendNotificationUseCase
                .send(tenantId, null, recipientId, recipientId, pushModel, NotificationChannel.PUSH_FCM)
                .onErrorResume(e -> {
                    log.warn("Push FCM notification failed for {}: {}", userId, e.getMessage());
                    return Mono.empty();
                })
                .then();

        return Mono.when(inApp, push);
    }

    private String defaultTenantId() {
        String configured = notifyProperties.getKernel().getDefaultTenantId();
        return configured != null && !configured.isBlank()
                ? configured
                : TenantContextHolder.PLATFORM_TENANT.toString();
    }

    @Override
    public Mono<Void> sendLocalized(UUID tenant, UUID userId, String templateKey, Map<String, Object> params) {
        if (notifier != null) {
            return notifyUser(tenant, userId, "IMPORTANT", templateKey, params, null, null, null);
        }
        String recipientId = userId.toString();
        String tenantId = tenant != null ? tenant.toString() : defaultTenantId();
        Map<String, Object> safe = params != null ? params : Map.of();
        NotificationModel inApp = new NotificationModel(templateKey, FR, safe, NotificationPriority.NORMAL);
        NotificationModel push = new NotificationModel(templateKey, FR, safe, NotificationPriority.HIGH);

        Mono<Void> inAppSend = sendNotificationUseCase
                .send(tenantId, null, recipientId, recipientId, inApp, NotificationChannel.IN_APP_WEBSOCKET)
                .onErrorResume(e -> {
                    log.warn("In-app notification {} failed for {}: {}", templateKey, userId, e.getMessage());
                    return Mono.empty();
                })
                .then();
        Mono<Void> pushSend = sendNotificationUseCase
                .send(tenantId, null, recipientId, recipientId, push, NotificationChannel.PUSH_FCM)
                .onErrorResume(e -> {
                    log.warn("Push notification {} failed for {}: {}", templateKey, userId, e.getMessage());
                    return Mono.empty();
                })
                .then();
        return Mono.when(inAppSend, pushSend);
    }

    @Override
    public Mono<Void> sendInApp(UUID tenant, UUID userId, String templateKey, Map<String, Object> params) {
        String recipientId = userId.toString();
        String tenantId = tenant != null ? tenant.toString() : defaultTenantId();
        NotificationModel inApp = new NotificationModel(templateKey, FR,
                params != null ? params : Map.of(), NotificationPriority.NORMAL);
        return sendNotificationUseCase
                .send(tenantId, null, recipientId, recipientId, inApp, NotificationChannel.IN_APP_WEBSOCKET)
                .onErrorResume(e -> {
                    log.warn("In-app notification {} failed for {}: {}", templateKey, userId, e.getMessage());
                    return Mono.empty();
                })
                .then();
    }

    @Override
    public Mono<Void> notifyUser(UUID tenant, UUID userId, String kind, String templateKey,
                                 Map<String, Object> params, String email, String phone, String pushTemplateKey) {
        return notifyUser(tenant, userId, kind, templateKey, params, email, phone, pushTemplateKey, null);
    }

    @Override
    public Mono<Void> notifyUser(UUID tenant, UUID userId, String kind, String templateKey,
                                 Map<String, Object> params, String email, String phone, String pushTemplateKey,
                                 Map<String, String> metadata) {
        if (notifier == null) {
            return sendLocalized(tenant, userId, templateKey, params);
        }
        var k = com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind.valueOf(kind);
        String tenantId = tenant != null ? tenant.toString() : defaultTenantId();
        boolean needsPhone = (k == com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind.CRITICAL
                || k == com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind.SECRET)
                && (phone == null || phone.isBlank());
        // a critical message reaches the person by WhatsApp / SMS too: their phone is the one the Go module holds
        Mono<String> phoneOf = !needsPhone || users == null ? Mono.justOrEmpty(phone)
                : users.findByCoreUserId(userId).mapNotNull(u -> u.getPhone())
                        .filter(ph -> !ph.isBlank()).onErrorResume(e -> Mono.empty());
        return phoneOf.map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty())
                .flatMap(ph -> notifyWith(k, tenantId, userId, templateKey, params, email, ph.orElse(null),
                        pushTemplateKey, metadata));
    }

    private Mono<Void> notifyWith(com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind k,
                                  String tenantId, UUID userId, String templateKey, Map<String, Object> params,
                                  String email, String phone, String pushTemplateKey, Map<String, String> metadata) {
        return notifier.notifyUser(new com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase
                        .UserNotification(tenantId, null, userId, INBOX_APPLICATION, templateKey,
                        params != null ? params : Map.of(), k,
                        new com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Contact(email, phone),
                        metadata != null && !metadata.isEmpty() ? metadata : Map.of("type", templateKey), pushTemplateKey))
                .doOnNext(sent -> log.debug("Notification {} to {} over {}", templateKey, userId, sent))
                .onErrorResume(e -> {
                    log.warn("Notification {} to {} failed: {}", templateKey, userId, e.getMessage());
                    return Mono.empty();
                })
                .then();
    }

    @Override
    public Mono<Void> notifyAddress(UUID tenant, String kind, String templateKey, Map<String, Object> params,
                                    String email, String phone) {
        return notifyAddress(tenant, kind, templateKey, params, email, phone, null);
    }

    @Override
    public Mono<Void> notifyAddress(UUID tenant, String kind, String templateKey, Map<String, Object> params,
                                    String email, String phone, String language) {
        if (notifier == null) {
            return Mono.empty();
        }
        var k = com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind.valueOf(kind);
        String tenantId = tenant != null ? tenant.toString() : defaultTenantId();
        return notifier.notifyAddress(new com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase
                        .AddressNotification(tenantId, language, templateKey, params != null ? params : Map.of(), k,
                        new com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Contact(email, phone)))
                .onErrorResume(e -> {
                    log.warn("Notification {} to an address failed: {}", templateKey, e.getMessage());
                    return Mono.empty();
                })
                .then();
    }
}
