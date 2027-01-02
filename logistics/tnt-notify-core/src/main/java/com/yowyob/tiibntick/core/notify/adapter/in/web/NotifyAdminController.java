package com.yowyob.tiibntick.core.notify.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Contact;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.application.service.ChannelPlan;
import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.yowyob.tiibntick.core.notify.application.port.in.IInAppInboxUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.ISendNotificationUseCase;
import com.yowyob.tiibntick.core.notify.domain.enums.NotificationChannel;
import com.yowyob.tiibntick.core.notify.domain.enums.NotificationPriority;
import com.yowyob.tiibntick.core.notify.domain.vo.NotificationModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.RestController;

import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Read-only view of how notifications are sent (spec 7.4 L9): which channels each kind of message uses. */
@RestController
@RequestMapping("/api/v1/admin/notifications")
@Tag(name = "Notification administration", description = "TNT_ADMIN: channel plan of the notification layer")
public class NotifyAdminController {

    private final NotifyProperties properties;

    private ISendNotificationUseCase sender;
    private IInAppInboxUseCase inbox;
    private com.yowyob.tiibntick.core.notify.infrastructure.adapter.kernel.KernelNotificationClient kernel;

    @Autowired(required = false)
    public void setKernel(com.yowyob.tiibntick.core.notify.infrastructure.adapter.kernel.KernelNotificationClient kernel) {
        this.kernel = kernel;
    }

    public NotifyAdminController(NotifyProperties properties) {
        this.properties = properties;
    }

    @Autowired(required = false)
    public void setSender(ISendNotificationUseCase sender) {
        this.sender = sender;
    }

    @Autowired(required = false)
    public void setInbox(IInAppInboxUseCase inbox) {
        this.inbox = inbox;
    }

    /** Body of the probe: who receives it, and on which address the e-mail goes. */
    public record ProbeRequest(java.util.UUID userId, @Size(max = TntInputLimits.MEDIUM_TEXT) String email, List<String> channels, Boolean matrix) {
        public ProbeRequest(java.util.UUID userId, String email, List<String> channels) {
            this(userId, email, channels, null);
        }
    }

    @Operation(summary = "Channels used by each kind of message (TNT_ADMIN)",
            description = "The effective plan (defaults overridden by tnt.notify.channels.<KIND>), what is added when "
                    + "the person's e-mail / phone is known, the SMS-after-WhatsApp rule and the deduplication window.")
    @GetMapping("/channel-plan")
    @RequirePermission(resource = "notify-admin", action = "read")
    public Mono<Map<String, Object>> channelPlan() {
        Map<String, Object> kinds = new LinkedHashMap<>();
        for (Kind kind : Kind.values()) {
            Map<String, Object> k = new LinkedHashMap<>();
            Contact both = new Contact("x@y.z", "+0");
            List<String> full = ChannelPlan.of(kind, both, properties.getChannels());
            k.put("channels", full);
            k.put("withoutAddress", ChannelPlan.of(kind, Contact.NONE, properties.getChannels()));
            k.put("smsOnlyIfWhatsappFailed", ChannelPlan.smsIsFallback(kind, full));
            k.put("overridden", properties.getChannels() != null && properties.getChannels().containsKey(kind.name()));
            kinds.put(kind.name(), k);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("kinds", kinds);
        out.put("dedupeSeconds", properties.getDedupeSeconds());
        if (kernel != null) {
            out.put("platformSender", kernel.platformSenderState());
        }
        out.put("note", "Push is skipped for a person seen online in the last 120 s (LIVE, INFO, IMPORTANT).");
        return Mono.just(out);
    }

    @Operation(summary = "Send one test message per channel and report what each channel really did (TNT_ADMIN)",
            description = "The business flows swallow channel failures (a broadcast counts \"sent\" even if the Kernel refused "
                    + "the message). This probe does not: for each requested channel (IN_APP, EMAIL, PUSH_FCM, WHATSAPP, "
                    + "SMS_LOCAL; default IN_APP and EMAIL) it answers the delivery status or the exact error. E-mail, "
                    + "WhatsApp and SMS need `email` / a phone in `email` as destination.")
    @PostMapping("/probe")
    @RequirePermission(resource = "notify-admin", action = "manage")
    public Mono<Map<String, Object>> probe(@Valid @RequestBody ProbeRequest request) {
        if (request == null || request.userId() == null) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "userId is mandatory"));
        }
        if (sender == null || inbox == null) {
            return Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "notification layer not wired"));
        }
        if (Boolean.TRUE.equals(request.matrix())) {
            return matrix(request);
        }
        List<String> channels = request.channels() == null || request.channels().isEmpty()
                ? List.of("IN_APP", "EMAIL") : request.channels();
        String tenant = properties.getKernel().getDefaultTenantId();
        NotificationModel model = new NotificationModel("notify.admin.broadcast", "fr-CM",
                Map.of("title", "Test TiiBnTick", "message", "Message de contrôle de l'administrateur."),
                NotificationPriority.NORMAL);
        return reactor.core.publisher.Flux.fromIterable(channels)
                .concatMap(ch -> probeOne(ch, tenant, request, model)
                        .map(result -> Map.entry(ch, result)))
                .collectList()
                .map(entries -> {
                    Map<String, Object> out = new LinkedHashMap<>();
                    entries.forEach(e -> out.put(e.getKey(), e.getValue()));
                    return out;
                });
    }

    private Mono<Object> probeOne(String channel, String tenant, ProbeRequest r, NotificationModel model) {
        Mono<Object> call;
        if ("IN_APP".equals(channel)) {
            call = inbox.send(r.userId(), "TNT_PROBE", "Test TiiBnTick", "Message de contrôle de l'administrateur.", null)
                    .map(m -> (Object) Map.of("status", "WRITTEN", "messageId", String.valueOf(m.id())));
        } else {
            NotificationChannel nc;
            try {
                nc = NotificationChannel.valueOf(channel);
            } catch (IllegalArgumentException e) {
                return Mono.just(Map.of("status", "UNKNOWN_CHANNEL"));
            }
            call = sender.send(tenant, null, r.userId().toString(), r.email() != null ? r.email() : r.userId().toString(),
                            model, nc)
                    .map(n -> (Object) Map.of("status", String.valueOf(n.getStatus()),
                            "error", String.valueOf(n.getErrorMessage())));
        }
        return call.onErrorResume(e -> Mono.just(Map.of("status", "ERROR", "error", String.valueOf(e.getMessage()))));
    }

    /**
     * One e-mail per identity x header combination, to find which one the Kernel accepts (the spec says the API key
     * alone is enough; the Core adds tenant and organization headers). Needs {@code email}; sends up to 7 e-mails.
     */
    private Mono<Map<String, Object>> matrix(ProbeRequest r) {
        if (kernel == null || r.email() == null || r.email().isBlank()) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "matrix needs an e-mail and the Kernel client"));
        }
        String tenant = properties.getKernel().getDefaultTenantId();
        String org = properties.getKernel().getDefaultOrganizationId();
        List<String[]> combos = List.of(
                new String[]{"API_KEY", "tenant+org"}, new String[]{"API_KEY", "tenant"}, new String[]{"API_KEY", "none"},
                new String[]{"SERVICE", "tenant+org"}, new String[]{"SERVICE", "tenant"}, new String[]{"SERVICE", "none"},
                new String[]{"PLATFORM", "tenant"});
        return reactor.core.publisher.Flux.fromIterable(combos)
                .concatMap(c -> {
                    var body = new com.yowyob.tiibntick.core.notify.infrastructure.adapter.kernel.dto.SendNotificationRequestDto(
                            r.userId(), r.email(), "EMAIL", null, "TiiBnTick - test " + c[0] + " / " + c[1],
                            "Test de la sonde : " + c[0] + " avec " + c[1], null, null);
                    // D-428: PLATFORM = the route for a backend with no user (API key only, tenant only)
                    Mono<String> answer = "PLATFORM".equals(c[0])
                            ? kernel.probePlatformSend(kernel.platformTenant(tenant), body)
                            : kernel.probeSend("SERVICE".equals(c[0]), c[1].startsWith("tenant") ? tenant : null,
                                    c[1].equals("tenant+org") ? org : null, body);
                    return answer.map(res -> Map.entry(c[0] + " / " + c[1], (Object) res));
                })
                .collectList()
                .map(es -> {
                    Map<String, Object> out = new LinkedHashMap<>();
                    es.forEach(e -> out.put(e.getKey(), e.getValue()));
                    return out;
                });
    }
}
