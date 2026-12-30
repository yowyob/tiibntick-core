package com.yowyob.tiibntick.core.notify.application.service.engine;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.notify.application.port.out.INotifyControlPort;
import com.yowyob.tiibntick.core.notify.application.port.out.INotifyOutboxStore;
import com.yowyob.tiibntick.core.notify.domain.model.OutboxEntry;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * What the administrator does with the automatic sending system: tune its settings and rules (validated, reasoned,
 * journaled), watch the outbox, replay a message that was given up on, cancel one that waits, read the statistics.
 */
public class NotifySupervisionService {

    public static final Set<String> CHANNELS = Set.of("IN_APP", "WEBSOCKET", "PUSH", "EMAIL", "SMS", "WHATSAPP");
    public static final Set<String> KINDS = Set.of("LIVE", "INFO", "IMPORTANT", "CRITICAL", "SECRET");

    /** A refused request: bad value or missing reason (400). */
    public static class InvalidRequestException extends RuntimeException {
        public InvalidRequestException(String message) {
            super(message);
        }
    }

    public record OutboxView(UUID id, String audience, UUID userId, String templateKey, String kind, String status,
                             int attempts, Instant availableAt, Instant createdAt, Instant sentAt, String sentChannels,
                             String lastError, String holdReason, boolean replayable) {
        static OutboxView of(OutboxEntry e) {
            return new OutboxView(e.id(), e.audience().name(), e.userId(), e.templateKey(), e.notifyKind(), e.status().name(),
                    e.attempts(), e.availableAt(), e.createdAt(), e.sentAt(), e.sentChannels(), e.lastError(), e.holdReason(),
                    e.payload() != null && (e.status() == OutboxEntry.Status.DEAD || e.status() == OutboxEntry.Status.CANCELLED));
        }
    }

    public record Stats(int hours, Map<String, Long> byStatus, Map<String, Long> topTemplates, int failurePercent,
                        OutboxProcessor.Alarm lastAlarm) {
    }

    private final INotifyControlPort control;
    private final INotifyOutboxStore store;
    private final IAdminActionRecorder journal;
    private final OutboxProcessor processor;

    public NotifySupervisionService(INotifyControlPort control, INotifyOutboxStore store, IAdminActionRecorder journal,
                                    OutboxProcessor processor) {
        this.control = control;
        this.store = store;
        this.journal = journal;
        this.processor = processor;
    }

    public Mono<NotifySettings> settings() {
        return control.settings();
    }

    public Mono<NotifySettings> updateSettings(NotifySettings s, String reason, UUID admin) {
        String why;
        try {
            why = reason(reason);
        } catch (InvalidRequestException e) {
            return Mono.error(e);
        }
        String problem = validate(s);
        if (problem != null) {
            return Mono.error(new InvalidRequestException(problem));
        }
        NotifySettings clean = new NotifySettings(s.enabled(), new TreeSet<>(s.channelsOff()), s.quietEnabled(),
                s.quietStartHour(), s.quietEndHour(), s.zone(), s.hourlyCap(), s.burstThreshold(), s.burstWindowSeconds(),
                s.dedupeSeconds(), s.maxAttempts(), s.backoffSeconds(), s.failureAlertPercent(), s.failureAlertMinVolume());
        return control.settings().flatMap(before -> control.updateSettings(clean, admin)
                .flatMap(after -> journal.record(new IAdminActionRecorder.AdminAction(admin, "NOTIFY_SETTINGS_CHANGED",
                        "NOTIFY_SETTINGS", "1", null, why, details(before, after))).thenReturn(after)));
    }

    public Mono<List<NotifyRule>> rules() {
        return control.rules();
    }

    public Mono<NotifyRule> upsertRule(NotifyRule rule, String reason, UUID admin) {
        String why;
        try {
            why = reason(reason);
        } catch (InvalidRequestException e) {
            return Mono.error(e);
        }
        String problem = validate(rule);
        if (problem != null) {
            return Mono.error(new InvalidRequestException(problem));
        }
        return control.upsertRule(rule, admin).flatMap(saved -> journal.record(new IAdminActionRecorder.AdminAction(admin,
                "NOTIFY_RULE_CHANGED", "NOTIFY_RULE", saved.eventKey(), null, why,
                Map.of("enabled", saved.enabled(), "kind", String.valueOf(saved.kind()),
                        "channels", String.valueOf(saved.channels()), "bypassQuiet", saved.bypassQuiet()))).thenReturn(saved));
    }

    public Mono<Boolean> deleteRule(String eventKey, String reason, UUID admin) {
        String why;
        try {
            why = reason(reason);
        } catch (InvalidRequestException e) {
            return Mono.error(e);
        }
        return control.deleteRule(eventKey).flatMap(deleted -> deleted
                ? journal.record(new IAdminActionRecorder.AdminAction(admin, "NOTIFY_RULE_DELETED", "NOTIFY_RULE", eventKey,
                        null, why, Map.of())).thenReturn(true)
                : Mono.just(false));
    }

    public Flux<OutboxView> outbox(String status, int limit, int offset) {
        OutboxEntry.Status st = null;
        if (status != null && !status.isBlank()) {
            try {
                st = OutboxEntry.Status.valueOf(status.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                return Flux.error(new InvalidRequestException("unknown status " + status));
            }
        }
        return store.list(st, Math.min(Math.max(limit, 1), 200), Math.max(offset, 0)).map(OutboxView::of);
    }

    public Mono<Boolean> replay(UUID id, String reason, UUID admin) {
        String why;
        try {
            why = reason(reason);
        } catch (InvalidRequestException e) {
            return Mono.error(e);
        }
        return store.replay(id).flatMap(done -> done
                ? journal.record(new IAdminActionRecorder.AdminAction(admin, "NOTIFY_REPLAY", "NOTIFY_OUTBOX", id.toString(),
                        null, why, Map.of())).thenReturn(true)
                : Mono.just(false));
    }

    public Mono<Boolean> cancel(UUID id, String reason, UUID admin) {
        String why;
        try {
            why = reason(reason);
        } catch (InvalidRequestException e) {
            return Mono.error(e);
        }
        return store.cancel(id).flatMap(done -> done
                ? journal.record(new IAdminActionRecorder.AdminAction(admin, "NOTIFY_CANCEL", "NOTIFY_OUTBOX", id.toString(),
                        null, why, Map.of())).thenReturn(true)
                : Mono.just(false));
    }

    public Mono<Stats> stats(int hours) {
        int h = Math.min(Math.max(hours, 1), 24 * 30);
        Instant since = Instant.now().minus(Duration.ofHours(h));
        return Mono.zip(store.countByStatusSince(since), store.countByTemplateSince(since, 20)).map(t -> {
            long dead = t.getT1().getOrDefault("DEAD", 0L);
            long total = dead + t.getT1().getOrDefault("SENT", 0L);
            return new Stats(h, t.getT1(), t.getT2(), total == 0 ? 0 : (int) (dead * 100 / total),
                    processor.lastAlarm().orElse(null));
        });
    }

    // ── validation ──────────────────────────────────────────────────────────

    private static String reason(String reason) {
        if (reason == null || reason.strip().length() < 3 || reason.strip().length() > 500) {
            throw new InvalidRequestException("a reason of 3 to 500 characters is required");
        }
        return reason.strip();
    }

    static String validate(NotifySettings s) {
        if (s == null) {
            return "settings are required";
        }
        if (!CHANNELS.containsAll(s.channelsOff())) {
            return "unknown channel in channelsOff (" + CHANNELS + ")";
        }
        if (s.quietStartHour() < 0 || s.quietStartHour() > 23 || s.quietEndHour() < 0 || s.quietEndHour() > 23) {
            return "quiet hours must be hours between 0 and 23";
        }
        try {
            ZoneId.of(s.zone());
        } catch (RuntimeException e) {
            return "unknown time zone " + s.zone();
        }
        if (s.hourlyCap() < 0 || s.hourlyCap() > 1000) {
            return "hourlyCap must be between 0 (no cap) and 1000";
        }
        if (s.burstThreshold() < 0 || s.burstThreshold() > 100 || s.burstWindowSeconds() < 0 || s.burstWindowSeconds() > 3600) {
            return "burstThreshold must be 0..100 and burstWindowSeconds 0..3600";
        }
        if (s.dedupeSeconds() < 0 || s.dedupeSeconds() > 3600) {
            return "dedupeSeconds must be between 0 and 3600";
        }
        if (s.maxAttempts() < 1 || s.maxAttempts() > 20 || s.backoffSeconds() < 1 || s.backoffSeconds() > 3600) {
            return "maxAttempts must be 1..20 and backoffSeconds 1..3600";
        }
        if (s.failureAlertPercent() < 1 || s.failureAlertPercent() > 100 || s.failureAlertMinVolume() < 1) {
            return "failureAlertPercent must be 1..100 and failureAlertMinVolume at least 1";
        }
        return null;
    }

    static String validate(NotifyRule r) {
        if (r == null || r.eventKey() == null || r.eventKey().isBlank() || r.eventKey().length() > 160) {
            return "eventKey is required (a template key, or a prefix ending with *)";
        }
        if (r.eventKey().indexOf('*') >= 0 && !r.eventKey().endsWith("*")) {
            return "* is only allowed at the end of eventKey";
        }
        if (r.kind() != null && !KINDS.contains(r.kind())) {
            return "unknown kind " + r.kind() + " (" + KINDS + ")";
        }
        if (r.channels() != null && !CHANNELS.containsAll(r.channels())) {
            return "unknown channel in channels (" + CHANNELS + ")";
        }
        if (r.dedupeSeconds() != null && (r.dedupeSeconds() < 0 || r.dedupeSeconds() > 3600)) {
            return "dedupeSeconds must be between 0 and 3600";
        }
        return null;
    }

    private static Map<String, Object> details(NotifySettings before, NotifySettings after) {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("before", before.toString());
        d.put("after", after.toString());
        return d;
    }
}
