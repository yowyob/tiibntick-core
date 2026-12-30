package com.yowyob.tiibntick.core.notify.application.service;

import com.yowyob.tiibntick.core.notify.application.port.in.IInAppInboxUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.ISendNotificationUseCase;
import com.yowyob.tiibntick.core.notify.application.port.out.IUserPresencePort;
import com.yowyob.tiibntick.core.notify.domain.enums.NotificationChannel;
import com.yowyob.tiibntick.core.notify.domain.enums.NotificationPriority;
import com.yowyob.tiibntick.core.notify.domain.vo.NotificationModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/**
 * Sends one message to one person over every channel {@link ChannelPlan} selects, each independently:
 * a failing channel is logged and skipped, never failing the others nor the business flow.
 */
public class UserNotifier implements INotifyUserUseCase {

    private static final Logger log = LoggerFactory.getLogger(UserNotifier.class);

    private final ISendNotificationUseCase channels;
    private final IInAppInboxUseCase inbox;
    private final Map<String, List<String>> overrides;
    private final IUserPresencePort presence;
    private volatile RecentMessages recent = new RecentMessages(0);

    /** Sends the same message to the same person once within this window (0 = off, the default). */
    public UserNotifier withDedupe(long seconds) {
        this.recent = new RecentMessages(seconds);
        return this;
    }

    public UserNotifier(ISendNotificationUseCase channels, IInAppInboxUseCase inbox,
                        Map<String, List<String>> overrides) {
        this(channels, inbox, overrides, null);
    }

    public UserNotifier(ISendNotificationUseCase channels, IInAppInboxUseCase inbox,
                        Map<String, List<String>> overrides, IUserPresencePort presence) {
        this.channels = channels;
        this.inbox = inbox;
        this.overrides = overrides;
        this.presence = presence;
    }

    @Override
    public Mono<List<String>> notifyUser(UserNotification n) {
        if (n == null || n.userId() == null || n.templateKey() == null) {
            return Mono.just(List.of());
        }
        if (!recent.firstTime(n.userId() + "|" + n.kind() + "|" + n.templateKey() + "|" + n.params(),
                System.currentTimeMillis())) {
            log.debug("Notification {} to {} already sent a moment ago: skipped", n.templateKey(), n.userId());
            return Mono.just(List.of());
        }
        return deliver(n, java.util.Set.of(), null);
    }

    /**
     * The automatic sending system's entry: no de-duplication here (the engine does it), the channels the administrator
     * switched off are removed, and a rule may replace the channels of the kind. Empty result: no channel accepted.
     */
    public Mono<List<String>> deliver(UserNotification n, java.util.Set<String> disabled, List<String> channelsOverride) {
        Kind kind = n.kind() == null ? Kind.INFO : n.kind();
        Map<String, List<String>> effective = overrides;
        if (channelsOverride != null && !channelsOverride.isEmpty()) {
            effective = new java.util.HashMap<>(overrides == null ? Map.of() : overrides);
            effective.put(kind.name(), channelsOverride);
        }
        List<String> plan = new java.util.ArrayList<>(ChannelPlan.of(kind, n.contact(), effective));
        plan.removeAll(disabled == null ? java.util.Set.of() : disabled);
        Contact contact = n.contact() == null ? Contact.NONE : n.contact();
        String user = n.userId().toString();
        NotificationModel model = NotificationModel.of(n.templateKey(), "fr",
                n.params() == null ? Map.of() : n.params());
        return dispatch(plan, kind, n.templateKey(), user, channel -> send(channel, n, user, contact, model));
    }

    @Override
    public Mono<List<String>> notifyAddress(AddressNotification n) {
        if (n == null || n.templateKey() == null) {
            return Mono.just(List.of());
        }
        Kind kind = n.kind() == null ? Kind.CRITICAL : n.kind();
        Contact contact = n.contact() == null ? Contact.NONE : n.contact();
        if (!recent.firstTime(contact.phone() + "|" + contact.email() + "|" + kind + "|" + n.templateKey() + "|"
                + n.params(), System.currentTimeMillis())) {
            return Mono.just(List.of());
        }
        return deliverAddress(n, java.util.Set.of(), null);
    }

    /** Same as {@link #deliver} for a person with no account. */
    public Mono<List<String>> deliverAddress(AddressNotification n, java.util.Set<String> disabled,
                                             List<String> channelsOverride) {
        Kind kind = n.kind() == null ? Kind.CRITICAL : n.kind();
        Contact contact = n.contact() == null ? Contact.NONE : n.contact();
        Map<String, List<String>> effective = overrides;
        if (channelsOverride != null && !channelsOverride.isEmpty()) {
            effective = new java.util.HashMap<>(overrides == null ? Map.of() : overrides);
            effective.put(kind.name(), channelsOverride);
        }
        List<String> plan = new java.util.ArrayList<>(ChannelPlan.addressOnly(ChannelPlan.of(kind, contact, effective)));
        plan.removeAll(disabled == null ? java.util.Set.of() : disabled);
        NotificationModel model = NotificationModel.of(n.templateKey(), "fr", n.params() == null ? Map.of() : n.params());
        String who = contact.phone() != null ? contact.phone() : String.valueOf(contact.email());
        return dispatch(plan, kind, n.templateKey(), who, channel -> switch (channel) {
            case ChannelPlan.EMAIL -> channels.send(n.tenantId(), n.organizationId(), null, contact.email(), model,
                    NotificationChannel.EMAIL);
            case ChannelPlan.SMS -> channels.send(n.tenantId(), n.organizationId(), null, contact.phone(), model,
                    NotificationChannel.SMS_LOCAL);
            default -> channels.send(n.tenantId(), n.organizationId(), null, contact.phone(), model,
                    NotificationChannel.WHATSAPP);
        });
    }

    /**
     * Runs every channel of the plan independently (a failing channel never stops the others). SMS, when it is only
     * WhatsApp's fallback, runs after WhatsApp and only if WhatsApp failed or was refused.
     *
     * <p>The channels run one after the other, not in parallel: a caller often notifies from inside its own transaction,
     * and each channel writes to the outbox in a transaction of its own; several of them subscribed at once on the
     * caller's transaction context suspend and resume its synchronizations concurrently, which loses them and makes the
     * caller's commit fail with "Transaction synchronization is not active" (found on the Market escrow, 2026-12-25).
     */
    private Mono<List<String>> dispatch(List<String> plan, Kind kind, String key, String who,
                                        java.util.function.Function<String, Mono<?>> send) {
        boolean smsFallback = ChannelPlan.smsIsFallback(kind, plan);
        Flux<String> direct = Flux.fromIterable(plan)
                .filter(c -> !(smsFallback && c.equals(ChannelPlan.SMS)))
                .concatMap(channel -> attempt(channel, key, who, send).flatMap(ok -> ok ? Mono.just(channel) : Mono.empty()));
        if (!smsFallback) {
            return direct.collectList();
        }
        return direct.collectList().flatMap(done -> done.contains(ChannelPlan.WHATSAPP) ? Mono.just(done)
                : attempt(ChannelPlan.SMS, key, who, send).map(ok -> {
                    List<String> all = new java.util.ArrayList<>(done);
                    if (ok) {
                        all.add(ChannelPlan.SMS);
                    }
                    return all;
                }));
    }

    /** {@code true} when the channel accepted the message: no error and not reported failed. */
    private Mono<Boolean> attempt(String channel, String key, String who, java.util.function.Function<String, Mono<?>> send) {
        return Mono.defer(() -> send.apply(channel))
                .map(r -> !(r instanceof com.yowyob.tiibntick.core.notify.domain.model.Notification nf
                        && nf.getStatus() == com.yowyob.tiibntick.core.notify.domain.enums.DeliveryStatus.FAILED))
                .defaultIfEmpty(true)
                .onErrorResume(e -> {
                    log.warn("Channel {} of {} for {} failed: {}", channel, key, who, e.getMessage());
                    return Mono.just(false);
                });
    }

    /**
     * The mobile push, sent smartly: with the priority of the message (high for anything that asks for action),
     * with its own neutral text when the message is a secret, and skipped for plain information and requests
     * when the person is using the app right now (the live channel and the inbox already reach them). Money,
     * incidents and secrets are always pushed. A presence that cannot be read counts as "not active".
     */
    private Mono<?> smartPush(UserNotification n, String user) {
        Kind kind = n.kind() == null ? Kind.INFO : n.kind();
        NotificationPriority priority = kind == Kind.INFO ? NotificationPriority.NORMAL : NotificationPriority.HIGH;
        String key = n.pushTemplateKey() != null ? n.pushTemplateKey() : n.templateKey();
        Map<String, Object> params = n.pushTemplateKey() != null ? Map.of()
                : n.params() == null ? Map.of() : n.params();
        NotificationModel push = new NotificationModel(key, "fr", params, priority);
        Mono<?> send = Mono.defer(() -> channels.send(n.tenantId(), n.organizationId(), user, user, push,
                NotificationChannel.PUSH_FCM));
        boolean skippable = (kind == Kind.INFO || kind == Kind.IMPORTANT || kind == Kind.LIVE) && presence != null;
        if (!skippable) {
            return send;
        }
        return presence.isActiveNow(n.tenantId(), n.userId())
                .onErrorReturn(false)
                .defaultIfEmpty(false)
                .flatMap(active -> active ? Mono.empty() : send);
    }

    private Mono<?> send(String channel, UserNotification n, String user, Contact contact, NotificationModel model) {
        return switch (channel) {
            case ChannelPlan.IN_APP -> inbox.sendLocalized(n.userId(), n.application(), n.templateKey(),
                    n.params(), "fr", n.metadata());
            case ChannelPlan.WEBSOCKET -> channels.send(n.tenantId(), n.organizationId(), user, user, model,
                    NotificationChannel.IN_APP_WEBSOCKET);
            case ChannelPlan.PUSH -> smartPush(n, user);
            case ChannelPlan.EMAIL -> channels.send(n.tenantId(), n.organizationId(), user, contact.email(), model,
                    NotificationChannel.EMAIL);
            case ChannelPlan.SMS -> channels.send(n.tenantId(), n.organizationId(), user, contact.phone(), model,
                    NotificationChannel.SMS_LOCAL);
            case ChannelPlan.WHATSAPP -> channels.send(n.tenantId(), n.organizationId(), user, contact.phone(),
                    model, NotificationChannel.WHATSAPP);
            default -> Mono.error(new IllegalArgumentException("Unknown channel " + channel));
        };
    }
}
