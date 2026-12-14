package com.yowyob.tiibntick.core.notify.adapter.in.web;

import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Contact;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.application.service.ChannelPlan;
import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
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

    public NotifyAdminController(NotifyProperties properties) {
        this.properties = properties;
    }

    @Operation(summary = "Channels used by each kind of message (TNT_ADMIN)",
            description = "The effective plan (defaults overridden by tnt.notify.channels.<KIND>), what is added when "
                    + "the person's e-mail / phone is known, the SMS-after-WhatsApp rule and the deduplication window.")
    @GetMapping("/channel-plan")
    @PreAuthorize("hasRole('TNT_ADMIN')")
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
        out.put("note", "Push is skipped for a person seen online in the last 120 s (LIVE, INFO, IMPORTANT).");
        return Mono.just(out);
    }
}
