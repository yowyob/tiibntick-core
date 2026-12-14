package com.yowyob.tiibntick.core.notify.application.service;

import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Contact;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The Kernel channels used for a {@link Kind} of message. Channels that need an address ({@code EMAIL},
 * {@code SMS}, {@code WHATSAPP}) are kept only when the caller knows one. Names are the Kernel's channel names.
 */
public final class ChannelPlan {

    public static final String IN_APP = "IN_APP";
    public static final String WEBSOCKET = "WEBSOCKET";
    public static final String PUSH = "PUSH";
    public static final String EMAIL = "EMAIL";
    public static final String SMS = "SMS";
    public static final String WHATSAPP = "WHATSAPP";

    private static final Map<Kind, List<String>> DEFAULTS = Map.of(
            Kind.LIVE, List.of(WEBSOCKET, PUSH),
            Kind.INFO, List.of(IN_APP, WEBSOCKET),
            Kind.IMPORTANT, List.of(IN_APP, WEBSOCKET, PUSH),
            Kind.CRITICAL, List.of(IN_APP, WEBSOCKET, PUSH, EMAIL, WHATSAPP, SMS),
            Kind.SECRET, List.of(IN_APP, WEBSOCKET, PUSH, EMAIL, WHATSAPP, SMS));

    private ChannelPlan() {
    }

    /** The channels for {@code kind}: {@code overrides} (from configuration) win over the defaults. */
    public static List<String> of(Kind kind, Contact contact, Map<String, List<String>> overrides) {
        List<String> wanted = overrides != null && overrides.get(kind.name()) != null
                ? overrides.get(kind.name()) : DEFAULTS.get(kind);
        Contact c = contact == null ? Contact.NONE : contact;
        List<String> out = new ArrayList<>();
        for (String channel : wanted) {
            String name = channel.trim().toUpperCase(java.util.Locale.ROOT);
            boolean reachable = switch (name) {
                case EMAIL -> notBlank(c.email());
                case SMS, WHATSAPP -> notBlank(c.phone());
                default -> true;
            };
            if (reachable && !out.contains(name)) {
                out.add(name);
            }
        }
        return out;
    }

    /** Channels that need no account, only an address. */
    public static List<String> addressOnly(List<String> plan) {
        return plan.stream().filter(c -> c.equals(EMAIL) || c.equals(SMS) || c.equals(WHATSAPP)).toList();
    }

    /**
     * SMS is the fallback of WhatsApp for {@link Kind#CRITICAL}: it is sent only when WhatsApp did not go through
     * (a secret uses both, so that it always arrives).
     */
    public static boolean smsIsFallback(Kind kind, List<String> plan) {
        return kind == Kind.CRITICAL && plan.contains(WHATSAPP) && plan.contains(SMS);
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
