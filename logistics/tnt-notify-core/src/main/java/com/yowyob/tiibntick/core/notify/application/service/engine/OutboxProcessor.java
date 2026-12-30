package com.yowyob.tiibntick.core.notify.application.service.engine;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.AddressNotification;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification;
import com.yowyob.tiibntick.core.notify.application.port.out.IKernelDeliveryQueryPort;
import com.yowyob.tiibntick.core.notify.application.port.out.INotifyControlPort;
import com.yowyob.tiibntick.core.notify.application.port.out.INotifyOutboxStore;
import com.yowyob.tiibntick.core.notify.application.service.UserNotifier;
import com.yowyob.tiibntick.core.notify.domain.model.NotificationDeliveryRecord;
import com.yowyob.tiibntick.core.notify.domain.model.OutboxEntry;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * The worker of the automatic sending system: one pass (see {@link #runOnce()}) retries failed messages, releases the
 * ones held by the quiet hours or the hourly cap, sends scheduled messages when they are due, folds bursts into a
 * digest, follows critical messages up in the Kernel delivery log (fallback to SMS when a channel failed afterwards)
 * and raises the alarm when too many messages end up undelivered. Several instances can run it together.
 */
public class OutboxProcessor {

    private static final Logger log = LoggerFactory.getLogger(OutboxProcessor.class);

    /** Template of the digest that replaces a burst of the same message (fr and en seeded in the i18n kernel). */
    public static final String DIGEST_TEMPLATE = "notify.digest";

    public static final int BATCH = 50;
    private static final Duration ABANDONED_AFTER = Duration.ofMinutes(5);
    private static final Duration TRACK_AFTER = Duration.ofMinutes(2);
    private static final Duration TRACK_UNTIL = Duration.ofMinutes(30);

    /** What one pass did, for the logs and the tests. */
    public record Pass(int delivered, int retried, int held, int digests, int tracked, int fallbacks) {
    }

    /** The last failure alarm, shown in the statistics. */
    public record Alarm(Instant at, long dead, long total, int percent) {
    }

    private final UserNotifier notifier;
    private final INotifyOutboxStore store;
    private final INotifyControlPort control;
    private final NotificationEngine engine;
    private final ObjectMapper json;
    private final MeterRegistry metrics;
    private final IKernelDeliveryQueryPort deliveries;
    private final String trackingTenant;
    private final String trackingOrganization;
    private final AtomicReference<Alarm> lastAlarm = new AtomicReference<>();

    public OutboxProcessor(UserNotifier notifier, INotifyOutboxStore store, INotifyControlPort control,
                           NotificationEngine engine, ObjectMapper json, MeterRegistry metrics,
                           IKernelDeliveryQueryPort deliveries, String trackingTenant, String trackingOrganization) {
        this.notifier = notifier;
        this.store = store;
        this.control = control;
        this.engine = engine;
        this.json = json;
        this.metrics = metrics;
        this.deliveries = deliveries;
        this.trackingTenant = trackingTenant;
        this.trackingOrganization = trackingOrganization;
    }

    public Optional<Alarm> lastAlarm() {
        return Optional.ofNullable(lastAlarm.get());
    }

    /** One pass of the worker; never fails. */
    public Mono<Pass> runOnce() {
        return control.settings().flatMap(settings -> {
            int[] n = new int[6];
            return store.claimDue(BATCH, ABANDONED_AFTER).concatMap(row -> process(row, settings).doOnNext(o -> {
                        switch (o) {
                            case SENT -> n[0]++;
                            case RETRY -> n[1]++;
                            case HELD -> n[2]++;
                            default -> { }
                        }
                    }))
                    .then(digests(settings).doOnNext(d -> n[3] += d))
                    .then(track(settings).doOnNext(t -> {
                        n[4] += t[0];
                        n[5] += t[1];
                    }))
                    .then(alarm(settings))
                    .then(Mono.fromSupplier(() -> new Pass(n[0], n[1], n[2], n[3], n[4], n[5])));
        }).onErrorResume(e -> {
            log.error("Notification worker pass failed: {}", e.toString());
            return Mono.just(new Pass(0, 0, 0, 0, 0, 0));
        });
    }

    private enum Outcome { SENT, RETRY, HELD, DEAD }

    /** Sends one claimed row (retry, release of a held message, due scheduled message). */
    Mono<Outcome> process(OutboxEntry row, NotifySettings settings) {
        Kind kind = kindOf(row);
        if (row.payload() == null) {
            return engine.failed(row, settings, kind, new IllegalStateException("no payload to send again"))
                    .thenReturn(Outcome.DEAD);
        }
        boolean quiet = !SendPolicy.immune(kind, false) && row.holdReason() != null && settings.quietEnabled()
                && SendPolicy.inQuietHours(settings, Instant.now());
        if (quiet) {
            return store.markHeld(row.id(), SendPolicy.quietEnd(settings, Instant.now()), "QUIET_HOURS").thenReturn(Outcome.HELD);
        }
        return control.ruleFor(row.templateKey()).map(r -> r.channels()).defaultIfEmpty(List.of()).onErrorReturn(List.of())
                .flatMap(channels -> send(row, settings, channels))
                .flatMap(ch -> ch.isEmpty()
                        ? Mono.<List<String>>error(new NotificationEngine.NoChannelAcceptedException())
                        : Mono.just(ch))
                .flatMap(ch -> store.markSent(row.id(), ch).doOnSuccess(v -> count("sent", kind)).thenReturn(Outcome.SENT))
                .onErrorResume(e -> engine.failed(row, settings, kind, e).thenReturn(
                        row.attempts() + 1 >= settings.maxAttempts() ? Outcome.DEAD : Outcome.RETRY));
    }

    private Mono<List<String>> send(OutboxEntry row, NotifySettings settings, List<String> channels) {
        try {
            if (row.audience() == OutboxEntry.Audience.ADDRESS) {
                return notifier.deliverAddress(json.readValue(row.payload(), AddressNotification.class),
                        settings.channelsOff(), channels);
            }
            return notifier.deliver(json.readValue(row.payload(), UserNotification.class), settings.channelsOff(), channels);
        } catch (Exception e) {
            return Mono.error(e);
        }
    }

    // ── bursts folded into a digest ─────────────────────────────────────────

    private Mono<Integer> digests(NotifySettings settings) {
        return store.claimGroupsDue(BATCH).collectList().flatMap(rows -> {
            Map<String, List<OutboxEntry>> byGroup = new LinkedHashMap<>();
            rows.forEach(r -> byGroup.computeIfAbsent(String.valueOf(r.groupKey()), k -> new ArrayList<>()).add(r));
            return Flux.fromIterable(byGroup.values()).concatMap(group -> digest(group, settings)).reduce(0, Integer::sum);
        }).defaultIfEmpty(0);
    }

    private Mono<Integer> digest(List<OutboxEntry> group, NotifySettings settings) {
        if (group.size() == 1) {
            return process(group.get(0), settings).thenReturn(1);
        }
        OutboxEntry first = group.get(0);
        try {
            UserNotification sample = json.readValue(first.payload(), UserNotification.class);
            UserNotification digest = new UserNotification(sample.tenantId(), sample.organizationId(), sample.userId(),
                    sample.application(), DIGEST_TEMPLATE, Map.of("count", group.size()), Kind.INFO, sample.contact(),
                    sample.metadata());
            OutboxEntry row = OutboxEntry.of(OutboxEntry.Audience.USER, first.userId(), DIGEST_TEMPLATE, Kind.INFO.name(),
                    json.writeValueAsString(digest), OutboxEntry.Status.SENDING, null, null, null, null, null);
            return store.markMerged(group.stream().map(OutboxEntry::id).toList())
                    .then(store.insert(row))
                    .flatMap(saved -> notifier.deliver(digest, settings.channelsOff(), List.of())
                            .flatMap(ch -> ch.isEmpty()
                                    ? Mono.<List<String>>error(new NotificationEngine.NoChannelAcceptedException())
                                    : Mono.just(ch))
                            .flatMap(ch -> store.markSent(saved.id(), ch).doOnSuccess(v -> count("digest", Kind.INFO)))
                            .onErrorResume(e -> engine.failed(saved, settings, Kind.INFO, e)))
                    .thenReturn(1);
        } catch (Exception e) {
            return Flux.fromIterable(group).concatMap(r -> engine.failed(r, settings, kindOf(r), e)).then(Mono.just(0));
        }
    }

    // ── follow-up of critical messages in the Kernel log ────────────────────

    private Mono<int[]> track(NotifySettings settings) {
        if (deliveries == null || trackingTenant == null || trackingTenant.isBlank()) {
            return Mono.just(new int[] {0, 0});
        }
        Instant now = Instant.now();
        return store.sentToTrack(now.minus(TRACK_AFTER), now.minus(TRACK_UNTIL), BATCH).collectList().flatMap(rows -> {
            if (rows.isEmpty()) {
                return Mono.just(new int[] {0, 0});
            }
            return deliveries.listDeliveries(trackingTenant, trackingOrganization).collectList()
                    .onErrorResume(e -> {
                        log.warn("Kernel delivery log unreadable, follow-up skipped: {}", e.toString());
                        return Mono.just(List.<NotificationDeliveryRecord>of());
                    })
                    .flatMap(records -> Flux.fromIterable(rows).concatMap(row -> followUp(row, records, settings))
                            .reduce(new int[] {0, 0}, (a, r) -> new int[] {a[0] + r[0], a[1] + r[1]}));
        });
    }

    /** A critical message whose channel failed after the Kernel accepted it is sent again by SMS, once. */
    private Mono<int[]> followUp(OutboxEntry row, List<NotificationDeliveryRecord> records, NotifySettings settings) {
        Instant from = row.sentAt().minusSeconds(60);
        Instant to = row.sentAt().plus(Duration.ofMinutes(10));
        boolean failed = records.stream().anyMatch(r -> row.userId().toString().equals(r.recipientUserId())
                && r.requestedAt() != null && !r.requestedAt().isBefore(from) && !r.requestedAt().isAfter(to)
                && ("FAILED".equalsIgnoreCase(r.status()) || "CANCELLED".equalsIgnoreCase(r.status())));
        Mono<int[]> done = store.markTracked(row.id()).thenReturn(new int[] {1, 0});
        if (!failed) {
            return done;
        }
        boolean smsAlready = row.sentChannels() != null && row.sentChannels().contains("SMS");
        if (row.payload() == null || smsAlready) {
            log.error("NOTIFICATION_DELIVERY_FAILED template={} kind={} user={} (no fallback possible)", row.templateKey(),
                    row.notifyKind(), row.userId());
            count("delivery_failed", kindOf(row));
            return done;
        }
        count("fallback", kindOf(row));
        log.warn("NOTIFICATION_FALLBACK_SMS template={} user={}", row.templateKey(), row.userId());
        try {
            UserNotification n = json.readValue(row.payload(), UserNotification.class);
            return notifier.deliver(n, settings.channelsOff(), List.of("SMS")).onErrorReturn(List.of())
                    .then(store.markTracked(row.id())).thenReturn(new int[] {1, 1});
        } catch (Exception e) {
            return done;
        }
    }

    // ── alarm ───────────────────────────────────────────────────────────────

    private Mono<Void> alarm(NotifySettings settings) {
        return store.countByStatusSince(Instant.now().minus(Duration.ofMinutes(15))).doOnNext(counts -> {
            long dead = counts.getOrDefault("DEAD", 0L);
            long total = dead + counts.getOrDefault("SENT", 0L);
            if (total >= settings.failureAlertMinVolume() && dead * 100 >= (long) settings.failureAlertPercent() * total) {
                int percent = (int) (dead * 100 / total);
                lastAlarm.set(new Alarm(Instant.now(), dead, total, percent));
                log.error("NOTIFICATION_FAILURE_ALARM {}% of the messages of the last 15 minutes were not delivered ({}/{})",
                        percent, dead, total);
                if (metrics != null) {
                    metrics.counter("tnt.notify.failure.alarm").increment();
                }
            }
        }).then();
    }

    private static Kind kindOf(OutboxEntry row) {
        try {
            return Kind.valueOf(row.notifyKind());
        } catch (RuntimeException e) {
            return Kind.INFO;
        }
    }

    private void count(String outcome, Kind kind) {
        if (metrics != null) {
            metrics.counter("tnt.notify.outbox", "outcome", outcome, "kind", kind.name()).increment();
        }
    }
}
