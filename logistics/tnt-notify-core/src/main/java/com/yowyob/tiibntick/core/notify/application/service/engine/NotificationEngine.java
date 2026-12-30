package com.yowyob.tiibntick.core.notify.application.service.engine;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.IScheduleNotificationUseCase;
import com.yowyob.tiibntick.core.notify.application.port.out.INotifyControlPort;
import com.yowyob.tiibntick.core.notify.application.port.out.INotifyOutboxStore;
import com.yowyob.tiibntick.core.notify.application.service.UserNotifier;
import com.yowyob.tiibntick.core.notify.domain.model.OutboxEntry;
import io.micrometer.core.instrument.MeterRegistry;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

/**
 * The entry of the automatic sending system (LA-2): every business notification goes through here. For each request:
 * the global switch and the rules catalogue, de-duplication, the sobriety policy (quiet hours, hourly cap, burst
 * grouping — never for critical messages or secrets), then a durable outbox row and the actual sending over the
 * Kernel channels. A failed sending is kept and retried by {@link OutboxProcessor}; a message held back or scheduled is
 * sent later by the same worker. A secret (a handover code) is never written to the outbox: it is retried a couple of times in
 * memory and its row only tracks the outcome.
 */
public class NotificationEngine implements INotifyUserUseCase, IScheduleNotificationUseCase {

    private static final Logger log = LoggerFactory.getLogger(NotificationEngine.class);
    private static final int SECRET_INLINE_RETRIES = 2;

    private final UserNotifier notifier;
    private final INotifyOutboxStore store;
    private final INotifyControlPort control;
    private final ObjectMapper json;
    private final MeterRegistry metrics;

    public NotificationEngine(UserNotifier notifier, INotifyOutboxStore store, INotifyControlPort control,
                              ObjectMapper json, MeterRegistry metrics) {
        this.notifier = notifier;
        this.store = store;
        this.control = control;
        this.json = json;
        this.metrics = metrics;
    }

    // ── a person with an account ────────────────────────────────────────────

    @Override
    public Mono<List<String>> notifyUser(UserNotification n) {
        if (n == null || n.userId() == null || n.templateKey() == null) {
            return Mono.just(List.of());
        }
        return Mono.zip(control.settings(), rule(n.templateKey())).flatMap(t -> {
            NotifySettings settings = t.getT1();
            Optional<NotifyRule> rule = t.getT2();
            Kind kind = effectiveKind(rule, n.kind());
            UserNotification request = withKind(n, kind);
            if (!settings.enabled() || rule.map(r -> !r.enabled()).orElse(false)) {
                return suppressed(request, settings.enabled() ? "RULE_OFF" : "GLOBAL_OFF").thenReturn(List.<String>of());
            }
            String dedupeKey = dedupeKey(request);
            int window = rule.map(NotifyRule::dedupeSeconds).filter(x -> x != null).orElse(settings.dedupeSeconds());
            Mono<Boolean> duplicate = window > 0
                    ? store.seenSince(dedupeKey, Instant.now().minusSeconds(window)) : Mono.just(false);
            return duplicate.flatMap(dup -> {
                if (dup) {
                    count("duplicate", kind);
                    return Mono.just(List.<String>of());
                }
                boolean bypass = rule.map(NotifyRule::bypassQuiet).orElse(false);
                if (SendPolicy.immune(kind, bypass)) {
                    return sendNow(request, settings, rule, dedupeKey, null);
                }
                Instant now = Instant.now();
                return Mono.zip(store.countSentSince(n.userId(), now.minusSeconds(3600)),
                                store.countSameSince(n.userId(), n.templateKey(),
                                        now.minusSeconds(Math.max(settings.burstWindowSeconds(), 1))))
                        .flatMap(counts -> {
                            SendPolicy.Decision d = SendPolicy.decide(settings, kind, bypass, now, counts.getT1(), counts.getT2());
                            return switch (d.action()) {
                                case SEND_NOW -> sendNow(request, settings, rule, dedupeKey, null);
                                case HOLD -> park(request, OutboxEntry.Status.HELD, d, dedupeKey, null);
                                case GROUP -> park(request, OutboxEntry.Status.GROUPED, d, dedupeKey, groupKey(request));
                            };
                        });
            });
        }).onErrorResume(e -> {
            // the sending system itself failing must never fail the business flow that asked for a message
            log.error("Notification engine failed for {}: {}", n.templateKey(), e.toString());
            return notifier.notifyUser(n);
        });
    }

    // ── a person with no account ────────────────────────────────────────────

    @Override
    public Mono<List<String>> notifyAddress(AddressNotification n) {
        if (n == null || n.templateKey() == null) {
            return Mono.just(List.of());
        }
        return Mono.zip(control.settings(), rule(n.templateKey())).flatMap(t -> {
            NotifySettings settings = t.getT1();
            Optional<NotifyRule> rule = t.getT2();
            Kind kind = effectiveKind(rule, n.kind() == null ? Kind.CRITICAL : n.kind());
            AddressNotification request = new AddressNotification(n.tenantId(), n.organizationId(), n.templateKey(),
                    n.params(), kind, n.contact());
            if (!settings.enabled() || rule.map(r -> !r.enabled()).orElse(false)) {
                count("suppressed", kind);
                return Mono.just(List.<String>of());
            }
            Contact contact = n.contact() == null ? Contact.NONE : n.contact();
            String dedupeKey = hash("addr|" + contact.phone() + "|" + contact.email() + "|" + kind + "|" + n.templateKey()
                    + "|" + n.params());
            int window = rule.map(NotifyRule::dedupeSeconds).filter(x -> x != null).orElse(settings.dedupeSeconds());
            Mono<Boolean> duplicate = window > 0
                    ? store.seenSince(dedupeKey, Instant.now().minusSeconds(window)) : Mono.just(false);
            return duplicate.flatMap(dup -> {
                if (dup) {
                    count("duplicate", kind);
                    return Mono.just(List.<String>of());
                }
                String payload = kind == Kind.SECRET ? null : write(request);
                OutboxEntry row = OutboxEntry.of(OutboxEntry.Audience.ADDRESS, null, n.templateKey(), kind.name(), payload,
                        OutboxEntry.Status.SENDING, null, null, dedupeKey, null, null);
                List<String> channels = rule.map(NotifyRule::channels).orElse(List.of());
                return store.insert(row).flatMap(saved -> finish(saved,
                        notifier.deliverAddress(request, settings.channelsOff(), channels), settings, kind));
            });
        }).onErrorResume(e -> {
            log.error("Notification engine failed for {}: {}", n.templateKey(), e.toString());
            return notifier.notifyAddress(n);
        });
    }

    // ── scheduled messages ──────────────────────────────────────────────────

    @Override
    public Mono<UUID> schedule(String key, UserNotification n, Instant at) {
        if (key == null || key.isBlank() || n == null || n.userId() == null || n.templateKey() == null || at == null) {
            return Mono.error(new IllegalArgumentException("key, user, template and instant are required"));
        }
        if (n.kind() == Kind.SECRET) {
            return Mono.error(new IllegalArgumentException("a secret is never scheduled: it would have to be stored"));
        }
        Kind kind = n.kind() == null ? Kind.INFO : n.kind();
        OutboxEntry row = OutboxEntry.of(OutboxEntry.Audience.USER, n.userId(), n.templateKey(), kind.name(),
                write(withKind(n, kind)), OutboxEntry.Status.SCHEDULED, at, null, null, null, key);
        return store.cancelScheduled(key).then(store.insert(row)).map(OutboxEntry::id)
                .doOnNext(id -> count("scheduled", kind));
    }

    @Override
    public Mono<Boolean> cancel(String key) {
        return store.cancelScheduled(key);
    }

    // ── internals ───────────────────────────────────────────────────────────

    private Mono<Optional<NotifyRule>> rule(String templateKey) {
        return control.ruleFor(templateKey).map(Optional::of).defaultIfEmpty(Optional.empty())
                .onErrorReturn(Optional.empty());
    }

    private static Kind effectiveKind(Optional<NotifyRule> rule, Kind asked) {
        Kind base = asked == null ? Kind.INFO : asked;
        return rule.map(NotifyRule::kind).filter(k -> k != null && !k.isBlank()).map(k -> {
            try {
                return Kind.valueOf(k);
            } catch (IllegalArgumentException e) {
                return base;
            }
        }).orElse(base);
    }

    private static UserNotification withKind(UserNotification n, Kind kind) {
        return n.kind() == kind ? n : new UserNotification(n.tenantId(), n.organizationId(), n.userId(), n.application(),
                n.templateKey(), n.params(), kind, n.contact(), n.metadata(), n.pushTemplateKey());
    }

    private Mono<List<String>> sendNow(UserNotification n, NotifySettings settings, Optional<NotifyRule> rule,
                                       String dedupeKey, String groupKey) {
        Kind kind = n.kind();
        String payload = kind == Kind.SECRET ? null : write(n);
        OutboxEntry row = OutboxEntry.of(OutboxEntry.Audience.USER, n.userId(), n.templateKey(), kind.name(), payload,
                OutboxEntry.Status.SENDING, null, null, dedupeKey, groupKey, null);
        List<String> channels = rule.map(NotifyRule::channels).orElse(List.of());
        return store.insert(row).flatMap(saved -> finish(saved,
                notifier.deliver(n, settings.channelsOff(), channels), settings, kind));
    }

    /** Records the outcome of a first try: sent, or kept for a retry, or (a secret) retried in memory then given up. */
    private Mono<List<String>> finish(OutboxEntry row, Mono<List<String>> attempt, NotifySettings settings, Kind kind) {
        Mono<List<String>> tried = attempt.flatMap(ch -> ch.isEmpty()
                ? Mono.<List<String>>error(new NoChannelAcceptedException()) : Mono.just(ch));
        if (kind == Kind.SECRET) {
            tried = tried.retryWhen(Retry.fixedDelay(SECRET_INLINE_RETRIES, Duration.ofSeconds(1)).filter(e -> true));
        }
        return tried.flatMap(ch -> store.markSent(row.id(), ch).doOnSuccess(v -> count("sent", kind)).thenReturn(ch))
                .onErrorResume(e -> failed(row, settings, kind, e).thenReturn(List.<String>of()));
    }

    Mono<Void> failed(OutboxEntry row, NotifySettings settings, Kind kind, Throwable e) {
        int attempts = row.attempts() + 1;
        String reason = e instanceof NoChannelAcceptedException ? "no channel accepted the message" : String.valueOf(e);
        boolean giveUp = row.payload() == null || attempts >= settings.maxAttempts();
        if (giveUp) {
            log.error("NOTIFICATION_DEAD template={} kind={} user={} attempts={}: {}", row.templateKey(), kind, row.userId(),
                    attempts, reason);
            count("dead", kind);
            return store.markDead(row.id(), attempts, reason);
        }
        Instant next = Instant.now().plusSeconds(SendPolicy.backoffSeconds(settings, attempts));
        log.warn("NOTIFICATION_RETRY template={} user={} attempt={} next={}: {}", row.templateKey(), row.userId(), attempts,
                next, reason);
        count("retry", kind);
        return store.markRetry(row.id(), attempts, next, reason);
    }

    private Mono<List<String>> park(UserNotification n, OutboxEntry.Status status, SendPolicy.Decision d, String dedupeKey,
                                    String groupKey) {
        OutboxEntry row = OutboxEntry.of(OutboxEntry.Audience.USER, n.userId(), n.templateKey(), n.kind().name(), write(n),
                status, d.availableAt(), d.reason(), dedupeKey, groupKey, null);
        count(status == OutboxEntry.Status.HELD ? "held" : "grouped", n.kind());
        return store.insert(row).thenReturn(List.<String>of());
    }

    private Mono<Void> suppressed(UserNotification n, String reason) {
        count("suppressed", n.kind());
        OutboxEntry row = OutboxEntry.of(OutboxEntry.Audience.USER, n.userId(), n.templateKey(), n.kind().name(), null,
                OutboxEntry.Status.SUPPRESSED, null, reason, null, null, null);
        return store.insert(row).then();
    }

    private String write(Object request) {
        try {
            return json.writeValueAsString(request);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Notification request is not serializable", e);
        }
    }

    /** A hash, so that the key never holds a parameter (a secret may be one). */
    private static String dedupeKey(UserNotification n) {
        return hash(n.userId() + "|" + n.kind() + "|" + n.templateKey() + "|" + n.params());
    }

    private static String groupKey(UserNotification n) {
        return n.userId() + "|" + n.templateKey();
    }

    static String hash(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private void count(String outcome, Kind kind) {
        if (metrics != null) {
            metrics.counter("tnt.notify.outbox", "outcome", outcome, "kind", kind == null ? "INFO" : kind.name()).increment();
        }
    }

    /** Every channel refused or failed: the message is kept for a retry. */
    static final class NoChannelAcceptedException extends RuntimeException {
        NoChannelAcceptedException() {
            super("no channel accepted the message", null, false, false);
        }
    }
}
