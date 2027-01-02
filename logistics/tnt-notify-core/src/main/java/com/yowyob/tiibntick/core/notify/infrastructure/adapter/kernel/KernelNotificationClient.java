package com.yowyob.tiibntick.core.notify.infrastructure.adapter.kernel;

import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import com.yowyob.tiibntick.core.notify.infrastructure.adapter.kernel.dto.NotificationDeliveryDto;
import com.yowyob.tiibntick.core.notify.infrastructure.adapter.kernel.dto.NotificationPreferenceDto;
import com.yowyob.tiibntick.core.notify.infrastructure.adapter.kernel.dto.NotificationProviderDto;
import com.yowyob.tiibntick.core.notify.infrastructure.adapter.kernel.dto.NotificationReminderDto;
import com.yowyob.tiibntick.core.notify.infrastructure.adapter.kernel.dto.NotificationTemplateDto;
import com.yowyob.tiibntick.core.notify.infrastructure.adapter.kernel.dto.SavePreferenceRequestDto;
import com.yowyob.tiibntick.core.notify.infrastructure.adapter.kernel.dto.SaveProviderRequestDto;
import com.yowyob.tiibntick.core.notify.infrastructure.adapter.kernel.dto.SaveReminderRequestDto;
import com.yowyob.tiibntick.core.notify.infrastructure.adapter.kernel.dto.SaveTemplateRequestDto;
import com.yowyob.tiibntick.core.notify.infrastructure.adapter.kernel.dto.SendNotificationRequestDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Thin typed client for the Kernel's (RT-comops) generic notification engine
 * ({@code /api/notifications/*} on {@code kernel-core.yowyob.com/kernel-api}).
 *
 * <p>Centralizes the 10 REST calls documented by the Kernel's OpenAPI spec
 * (tag {@code notification-controller}) so every hexagonal port adapter in
 * this module shares the same WebClient wiring, URI paths, and error
 * handling. Individual adapters ({@link KernelDeliveryProviderAdapter},
 * {@link KernelNotificationPreferenceAdapter}, etc.) map between these wire
 * DTOs and tnt-notify-core's own domain vocabulary.
 *
 * <p>Every call requires {@code X-Tenant-Id} and {@code X-Organization-Id}
 * headers — undocumented in the Kernel's OpenAPI spec but enforced by its
 * gateway middleware (confirmed against the real {@code kernel-core.yowyob.com/kernel-api}:
 * missing either header fails closed with {@code TENANT_CONTEXT_REQUIRED} /
 * {@code ORGANIZATION_CONTEXT_REQUIRED} before the request even reaches the
 * notification service).
 *
 * @author MANFOUO Braun
 */
@Component
public class KernelNotificationClient {

    private static final Logger log = LoggerFactory.getLogger(KernelNotificationClient.class);

    private static final String DELIVERIES_PATH = "/api/notifications/deliveries";
    private static final String PLATFORM_DELIVERIES_PATH = "/api/notifications/platform-deliveries";
    private static final String PREFERENCES_PATH = "/api/notifications/preferences";
    private static final String PREFERENCES_BY_USER_PATH = "/api/notifications/preferences/users/{userId}";
    private static final String PROVIDERS_PATH = "/api/notifications/providers";
    private static final String REMINDERS_PATH = "/api/notifications/reminders";
    private static final String TEMPLATES_PATH = "/api/notifications/templates";
    private static final String INBOX_PATH = "/api/notifications/inbox";
    private static final String INBOX_READ_PATH = "/api/notifications/inbox/{deliveryId}/read";

    private final WebClient kernelWebClient;
    private final NotifyProperties properties;

    public KernelNotificationClient(@Qualifier("kernelWebClient") WebClient kernelWebClient,
            NotifyProperties properties) {
        this.kernelWebClient = kernelWebClient;
        this.properties = properties;
    }

    /**
     * In-app inbox (lot C-36 moved to the Kernel, decision D-157). The Kernel inbox is per user: it is read and
     * marked with the caller's own token ({@code kernelUserWebClient}, which relays the request's bearer). An
     * in-app message is written for another user (the sender is told a courier applied, ...), often outside any
     * request, so it is sent with the platform service account ({@code kernelServiceAccountWebClient}). Both are
     * optional beans of the application: without them the inbox calls fail explicitly.
     */
    private WebClient kernelUserWebClient;
    private WebClient kernelServiceAccountWebClient;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setKernelUserWebClient(@Qualifier("kernelUserWebClient") WebClient kernelUserWebClient) {
        this.kernelUserWebClient = kernelUserWebClient;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setKernelServiceAccountWebClient(
            @Qualifier("kernelServiceAccountWebClient") WebClient kernelServiceAccountWebClient) {
        this.kernelServiceAccountWebClient = kernelServiceAccountWebClient;
    }

    // ── In-app inbox (channel IN_APP) ────────────────────────────────────────

    /** Writes one message into {@code request.recipientUserId}'s Kernel inbox (channel {@code IN_APP}). */
    public Mono<NotificationDeliveryDto> sendInApp(SendNotificationRequestDto request) {
        return viaPlatformOrEngine(null, request, () -> sendInAppWithServiceAccount(request));
    }

    private Mono<NotificationDeliveryDto> sendInAppWithServiceAccount(SendNotificationRequestDto request) {
        return Mono.defer(() -> {
            WebClient web = require(kernelServiceAccountWebClient, "kernelServiceAccountWebClient");
            var responseSpec = web.post()
                    .uri(DELIVERIES_PATH)
                    .headers(h -> tenantHeaders(h, null, null))
                    .bodyValue(request)
                    .retrieve();
            return bodyOrPropagate(responseSpec, NotificationDeliveryDto.class);
        });
    }

    /** The caller's Kernel inbox, optionally limited to one application. Errors propagate (no silent empty inbox). */
    public Flux<NotificationDeliveryDto> inbox(String application) {
        return Flux.defer(() -> {
            WebClient web = require(kernelUserWebClient, "kernelUserWebClient");
            return web.get()
                    .uri(b -> {
                        b.path(INBOX_PATH);
                        if (application != null && !application.isBlank()) b.queryParam("application", application);
                        return b.build();
                    })
                    // No tenant headers: the Kernel answers 401 when X-Tenant-Id (the notification system tenant) is not the
                    // tenant of the caller's own token, and the inbox belongs to the caller whatever the tenant
                    // (proved on kernel-core-dev, 2026-12-14: 200 without the header, 401 with it).
                    .retrieve()
                    .bodyToFlux(NotificationDeliveryDto.class);
        });
    }

    /** Marks one message of the caller's Kernel inbox as read; emits the message as the Kernel now holds it. */
    public Mono<NotificationDeliveryDto> markInboxRead(UUID deliveryId) {
        return Mono.defer(() -> {
            WebClient web = require(kernelUserWebClient, "kernelUserWebClient");
            var responseSpec = web.post()
                    .uri(INBOX_READ_PATH, deliveryId)
                    // Same rule as the inbox read: the caller's own token decides the tenant.
                    .retrieve();
            return bodyOrPropagate(responseSpec, NotificationDeliveryDto.class);
        });
    }

    /**
     * The client for the Kernel notification engine ({@code /api/notifications/deliveries|templates|...}). The engine
     * refuses a call that carries only the platform API key (live, 2026-12-15: 403 on every send, so no e-mail,
     * WhatsApp or SMS ever left): it needs the platform service account's session, as the in-app writes already used.
     * Without that bean (tests, a server with no service account) the plain client is kept.
     */
    private WebClient engine() {
        return kernelServiceAccountWebClient != null ? kernelServiceAccountWebClient : kernelWebClient;
    }

    /**
     * Diagnostic send used by the admin probe: one raw POST with the chosen identity ({@code serviceAccount} adds the
     * service account's Bearer, otherwise only the platform API key) and the chosen tenant / organization headers (a
     * {@code null} one is not sent). Answers {@code "<http status> <body start>"} and never fails on a refusal, so the
     * administrator sees exactly what the Kernel answers to each combination.
     */
    public Mono<String> probeSend(boolean serviceAccount, String tenantId, String organizationId,
            SendNotificationRequestDto request) {
        WebClient web = serviceAccount && kernelServiceAccountWebClient != null ? kernelServiceAccountWebClient
                : kernelWebClient;
        return web.post()
                .uri(DELIVERIES_PATH)
                .headers(h -> {
                    if (tenantId != null) {
                        h.set("X-Tenant-Id", tenantId);
                    }
                    if (organizationId != null) {
                        h.set("X-Organization-Id", organizationId);
                    }
                })
                .bodyValue(request)
                .exchangeToMono(r -> r.bodyToMono(String.class).defaultIfEmpty("")
                        .map(b -> r.statusCode().value() + " " + (b.length() > 240 ? b.substring(0, 240) : b)))
                .onErrorResume(e -> Mono.just("ERROR " + e.getMessage()));
    }

    private static WebClient require(WebClient web, String name) {
        if (web == null) {
            throw new KernelContextMissingException("No " + name + " bean: the Kernel in-app inbox is unavailable");
        }
        return web;
    }

    // ── Deliveries ───────────────────────────────────────────────────────────

    public Mono<NotificationDeliveryDto> send(String tenantId, String organizationId,
            SendNotificationRequestDto request) {
        return viaPlatformOrEngine(tenantId, request, () -> sendWithEngine(tenantId, organizationId, request));
    }

    private Mono<NotificationDeliveryDto> sendWithEngine(String tenantId, String organizationId,
            SendNotificationRequestDto request) {
        return Mono.defer(() -> {
            var responseSpec = engine().post()
                    .uri(DELIVERIES_PATH)
                    .headers(h -> tenantHeaders(h, tenantId, organizationId))
                    .bodyValue(request)
                    .retrieve();
            return bodyOrPropagate(responseSpec, NotificationDeliveryDto.class);
        });
    }

    // ── D-428: platform route with automatic fallback ────────────────────────

    /** When the Kernel last refused the platform route (401/403) and until when it is not tried again; null = not refused. */
    private volatile java.time.Instant platformRefusedUntil;
    /** The Kernel accepted the platform route at least once since the last refusal. */
    private volatile boolean platformAccepted;
    private java.time.Clock clock = java.time.Clock.systemUTC();

    void setClock(java.time.Clock clock) {
        this.clock = clock;
    }

    /**
     * What the platform route is doing now, for the administrator: the configured mode and, in {@code AUTO}, whether the
     * Kernel accepts it ({@code ACCEPTED}), refuses it ({@code REFUSED}, tried again at {@code retryAt}) or was not asked yet.
     */
    public java.util.Map<String, Object> platformSenderState() {
        java.util.Map<String, Object> out = new java.util.LinkedHashMap<>();
        out.put("mode", properties.getKernel().getPlatformSender().name());
        java.time.Instant until = platformRefusedUntil;
        boolean refused = until != null && clock.instant().isBefore(until);
        out.put("state", refused ? "REFUSED" : platformAccepted ? "ACCEPTED" : "UNKNOWN");
        if (refused) {
            out.put("retryAt", until.toString());
        }
        return out;
    }

    /**
     * Sends by the platform route or by the engine route with the service account, following
     * {@code tnt.notify.kernel.platform-sender}. In {@code AUTO} a refusal (401/403) or an absence (404/405, a Kernel build without the
     * route) of the platform route means nothing was sent: the message goes by the engine route, and the platform route is not asked again before the retry delay. Any other
     * error (400 invalid message, 5xx, timeout) is the Kernel's answer about this message and is not turned into a fallback.
     */
    private Mono<NotificationDeliveryDto> viaPlatformOrEngine(String tenantId, SendNotificationRequestDto request,
            java.util.function.Supplier<Mono<NotificationDeliveryDto>> engineRoute) {
        var mode = properties.getKernel().getPlatformSender();
        if (mode == NotifyProperties.Kernel.PlatformSenderMode.OFF) {
            return engineRoute.get();
        }
        if (mode == NotifyProperties.Kernel.PlatformSenderMode.ON) {
            return sendAsPlatform(tenantId, request);
        }
        java.time.Instant until = platformRefusedUntil;
        if (until != null && clock.instant().isBefore(until)) {
            return engineRoute.get();
        }
        return sendAsPlatform(tenantId, request)
                .doOnNext(d -> {
                    if (!platformAccepted) {
                        log.info("Kernel platform-deliveries route accepted: notifications now leave as a platform backend");
                    }
                    platformAccepted = true;
                    platformRefusedUntil = null;
                })
                .onErrorResume(WebClientResponseException.class, e -> {
                    int status = e.getStatusCode().value();
                    if (status != 401 && status != 403 && status != 404 && status != 405) {
                        return Mono.error(e);
                    }
                    if (platformRefusedUntil == null || !clock.instant().isBefore(platformRefusedUntil)) {
                        log.warn("Kernel refused the platform-deliveries route (HTTP {}): using /deliveries, asking again in {}"
                                + " (the Kernel must list this client id in iwm.notifications.platform-senders)", status,
                                properties.getKernel().getPlatformSenderRetryAfter());
                    }
                    platformAccepted = false;
                    platformRefusedUntil = clock.instant().plus(properties.getKernel().getPlatformSenderRetryAfter());
                    return engineRoute.get();
                });
    }

    /**
     * D-428 — a send as a BACKEND (Kernel {@code PlatformNotificationSenderPolicy}): the plain platform client, so the
     * platform API key and NO bearer (the Kernel refuses the route when a user is behind the call), the recipient's
     * space in {@code X-Tenant-Id} and no organization (a platform-level notification goes through the channels Yowyob
     * configured, never an organization's provider). No permission, no subscription and no service account is needed.
     */
    public Mono<NotificationDeliveryDto> sendAsPlatform(String tenantId, SendNotificationRequestDto request) {
        return Mono.defer(() -> {
            String tenant = platformTenant(tenantId);
            var responseSpec = kernelWebClient.post()
                    .uri(PLATFORM_DELIVERIES_PATH)
                    .header("X-Tenant-Id", tenant)
                    .bodyValue(request)
                    .retrieve();
            return bodyOrPropagate(responseSpec, NotificationDeliveryDto.class);
        });
    }

    /**
     * The recipient's space for a platform-level send: the caller's, else the configured default, else the platform's
     * unique tenant (D-211: the one tenant where every TiiBnTick user lives), so the call never leaves without one.
     */
    public String platformTenant(String given) {
        if (given != null && !given.isBlank()) {
            return given;
        }
        String configured = properties.getKernel().getDefaultTenantId();
        return configured != null && !configured.isBlank() ? configured
                : com.yowyob.tiibntick.common.tenant.PlatformTenant.id().toString();
    }

    /** Diagnostic twin of {@link #sendAsPlatform}: answers {@code "<http status> <body start>"} and never fails on a refusal. */
    public Mono<String> probePlatformSend(String tenantId, SendNotificationRequestDto request) {
        return kernelWebClient.post()
                .uri(PLATFORM_DELIVERIES_PATH)
                .headers(h -> {
                    if (tenantId != null) {
                        h.set("X-Tenant-Id", tenantId);
                    }
                })
                .bodyValue(request)
                .exchangeToMono(r -> r.bodyToMono(String.class).defaultIfEmpty("")
                        .map(b -> r.statusCode().value() + " " + (b.length() > 240 ? b.substring(0, 240) : b)))
                .onErrorResume(e -> Mono.just("ERROR " + e.getMessage()));
    }

    public Flux<NotificationDeliveryDto> listDeliveries(String tenantId, String organizationId) {
        return Flux.defer(() -> {
            var responseSpec = engine().get()
                    .uri(DELIVERIES_PATH)
                    .headers(h -> tenantHeaders(h, tenantId, organizationId))
                    .retrieve();
            return bodyListFailOpen(responseSpec, NotificationDeliveryDto.class, "listDeliveries");
        })
                .onErrorResume(KernelContextMissingException.class, ex -> failOpen(ex));
    }

    // ── Preferences ──────────────────────────────────────────────────────────

    public Mono<NotificationPreferenceDto> savePreference(String tenantId, String organizationId,
            SavePreferenceRequestDto request) {
        return Mono.defer(() -> {
            var responseSpec = engine().post()
                    .uri(PREFERENCES_PATH)
                    .headers(h -> tenantHeaders(h, tenantId, organizationId))
                    .bodyValue(request)
                    .retrieve();
            return bodyOrPropagate(responseSpec, NotificationPreferenceDto.class);
        });
    }

    public Flux<NotificationPreferenceDto> listPreferences(String tenantId, String organizationId, String userId) {
        return Flux.defer(() -> {
            var responseSpec = engine().get()
                    .uri(PREFERENCES_BY_USER_PATH, userId)
                    .headers(h -> tenantHeaders(h, tenantId, organizationId))
                    .retrieve();
            return bodyListFailOpen(responseSpec, NotificationPreferenceDto.class, "listPreferences userId=" + userId);
        })
                .onErrorResume(KernelContextMissingException.class, ex -> failOpen(ex));
    }

    // ── Providers ────────────────────────────────────────────────────────────

    public Flux<NotificationProviderDto> listProviders(String tenantId, String organizationId) {
        return Flux.defer(() -> {
            var responseSpec = engine().get()
                    .uri(PROVIDERS_PATH)
                    .headers(h -> tenantHeaders(h, tenantId, organizationId))
                    .retrieve();
            return bodyListFailOpen(responseSpec, NotificationProviderDto.class, "listProviders");
        })
                .onErrorResume(KernelContextMissingException.class, ex -> failOpen(ex));
    }

    public Mono<NotificationProviderDto> saveProvider(String tenantId, String organizationId,
            SaveProviderRequestDto request) {
        return Mono.defer(() -> {
            var responseSpec = engine().post()
                    .uri(PROVIDERS_PATH)
                    .headers(h -> tenantHeaders(h, tenantId, organizationId))
                    .bodyValue(request)
                    .retrieve();
            return bodyOrPropagate(responseSpec, NotificationProviderDto.class);
        });
    }

    // ── Reminders ────────────────────────────────────────────────────────────

    public Flux<NotificationReminderDto> listReminders(String tenantId, String organizationId) {
        return Flux.defer(() -> {
            var responseSpec = engine().get()
                    .uri(REMINDERS_PATH)
                    .headers(h -> tenantHeaders(h, tenantId, organizationId))
                    .retrieve();
            return bodyListFailOpen(responseSpec, NotificationReminderDto.class, "listReminders");
        })
                .onErrorResume(KernelContextMissingException.class, ex -> failOpen(ex));
    }

    public Mono<NotificationReminderDto> saveReminder(String tenantId, String organizationId,
            SaveReminderRequestDto request) {
        return Mono.defer(() -> {
            var responseSpec = engine().post()
                    .uri(REMINDERS_PATH)
                    .headers(h -> tenantHeaders(h, tenantId, organizationId))
                    .bodyValue(request)
                    .retrieve();
            return bodyOrPropagate(responseSpec, NotificationReminderDto.class);
        });
    }

    // ── Templates ────────────────────────────────────────────────────────────

    public Flux<NotificationTemplateDto> listTemplates(String tenantId, String organizationId) {
        return Flux.defer(() -> {
            var responseSpec = engine().get()
                    .uri(TEMPLATES_PATH)
                    .headers(h -> tenantHeaders(h, tenantId, organizationId))
                    .retrieve();
            return bodyListFailOpen(responseSpec, NotificationTemplateDto.class, "listTemplates");
        })
                .onErrorResume(KernelContextMissingException.class, ex -> failOpen(ex));
    }

    public Mono<NotificationTemplateDto> saveTemplate(String tenantId, String organizationId,
            SaveTemplateRequestDto request) {
        return Mono.defer(() -> {
            var responseSpec = engine().post()
                    .uri(TEMPLATES_PATH)
                    .headers(h -> tenantHeaders(h, tenantId, organizationId))
                    .bodyValue(request)
                    .retrieve();
            return bodyOrPropagate(responseSpec, NotificationTemplateDto.class);
        });
    }

    // ── Wire format ──────────────────────────────────────────────────────────

    /**
     * The Kernel notification engine answers with the bare object or array ({@code NotificationDelivery},
     * {@code NotificationDelivery[]}, ...), not with the {@code {success, data, ...}} envelope the other
     * Kernel services use (see the 200 responses of {@code /api/notifications/*} in the OpenAPI spec). Unwrapping
     * an envelope here made every send fail to decode and every read come back empty.
     */
    private static <T> Mono<T> bodyOrPropagate(WebClient.ResponseSpec responseSpec, Class<T> type) {
        return responseSpec.bodyToMono(type);
    }

    /** Fail-open list read: a missing resource or any Kernel error yields an empty list, as for the other Kernel reads. */
    private static <T> Flux<T> bodyListFailOpen(WebClient.ResponseSpec responseSpec, Class<T> type, String description) {
        return responseSpec.bodyToFlux(type)
                .onErrorResume(WebClientResponseException.NotFound.class, ex -> {
                    log.debug("{}: not found in Kernel", description);
                    return Flux.empty();
                })
                .onErrorResume(Exception.class, ex -> {
                    log.warn("{}: Kernel bridge error: {}", description, ex.getMessage());
                    return Flux.empty();
                });
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private static final long MISSING_CONTEXT_WARN_EVERY_MS = 60_000;
    private final java.util.concurrent.atomic.AtomicLong lastMissingContextWarn =
            new java.util.concurrent.atomic.AtomicLong();

    /**
     * Reads follow the fail-open contract of of the Kernel reads (a Kernel that cannot answer yields an
     * empty list): a deployment without the default tenant/organization must not turn every history poll into
     * an error. Writes ({@code send}, {@code save*}) still fail explicitly. Warned at most once a minute, since
     * the front polls.
     */
    private <T> Flux<T> failOpen(KernelContextMissingException ex) {
        long now = System.currentTimeMillis();
        long last = lastMissingContextWarn.get();
        if (now - last >= MISSING_CONTEXT_WARN_EVERY_MS && lastMissingContextWarn.compareAndSet(last, now)) {
            log.warn("Kernel notification read skipped, returning an empty list: {}", ex.getMessage());
        }
        return Flux.empty();
    }

    /**
     * Applies the tenant/organization context the Kernel requires on every call.
     *
     * <p>An organization belongs to exactly one tenant, so the two are resolved <b>as a pair</b>. When the
     * caller names an organization, its tenant (or the default one) goes with it. When the caller names
     * none — the usual case: a business module only knows its own tenant — the platform notification
     * organization is used together with <i>its own</i> tenant: sending the business tenant next to the
     * notification organization would be refused by the Kernel as a mismatch.
     * When nothing is configured the call fails here with an explicit message instead of being rejected by
     * the Kernel with {@code ORGANIZATION_CONTEXT_REQUIRED}.
     */
    private void tenantHeaders(HttpHeaders headers, String tenantId, String organizationId) {
        boolean organizationGiven = organizationId != null && !organizationId.isBlank();
        String defaultOrganization = properties.getKernel().getDefaultOrganizationId();
        boolean usesDefaultOrganization = !organizationGiven
                && defaultOrganization != null && !defaultOrganization.isBlank();
        String tenant = usesDefaultOrganization
                ? requireContext("tenant", properties.getKernel().getDefaultTenantId(), tenantId)
                : requireContext("tenant", tenantId, properties.getKernel().getDefaultTenantId());
        headers.set("X-Tenant-Id", tenant);
        headers.set("X-Organization-Id", requireContext("organization", organizationId, defaultOrganization));
    }

    private static String requireContext(String what, String given, String configuredDefault) {
        if (given != null && !given.isBlank()) {
            return given;
        }
        if (configuredDefault != null && !configuredDefault.isBlank()) {
            return configuredDefault;
        }
        throw new KernelContextMissingException("No " + what + " for the Kernel notification call and no default configured "
                + "(tnt.notify.kernel.default-" + what + "-id / TNT_NOTIFY_KERNEL_DEFAULT_"
                + what.toUpperCase() + "_ID)");
    }
}
