package com.yowyob.tiibntick.core.notify.application.service.engine;

import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;

/**
 * The sobriety of the sending (D-273): quiet hours, hourly cap and burst grouping. Pure, so that every rule is tested
 * on its own. A critical message, a secret or a rule that bypasses the quiet hours is never held, capped nor grouped.
 */
public final class SendPolicy {

    public enum Action { SEND_NOW, HOLD, GROUP }

    public record Decision(Action action, Instant availableAt, String reason) {
        static Decision now() {
            return new Decision(Action.SEND_NOW, null, null);
        }
    }

    private SendPolicy() {
    }

    public static boolean immune(Kind kind, boolean ruleBypass) {
        return ruleBypass || kind == Kind.CRITICAL || kind == Kind.SECRET;
    }

    /**
     * @param sentLastHour    messages of this person (not critical, not secret) sent or under way in the last hour
     * @param sameInBurstWindow messages of the same kind to this person within the burst window
     */
    public static Decision decide(NotifySettings s, Kind kind, boolean ruleBypass, Instant now, long sentLastHour,
                                  long sameInBurstWindow) {
        if (immune(kind, ruleBypass)) {
            return Decision.now();
        }
        if (s.quietEnabled() && inQuietHours(s, now)) {
            return new Decision(Action.HOLD, quietEnd(s, now), "QUIET_HOURS");
        }
        if (s.hourlyCap() > 0 && sentLastHour >= s.hourlyCap()) {
            return new Decision(Action.HOLD, now.truncatedTo(ChronoUnit.HOURS).plus(1, ChronoUnit.HOURS), "HOURLY_CAP");
        }
        if (s.burstThreshold() > 0 && s.burstWindowSeconds() > 0 && sameInBurstWindow >= s.burstThreshold()) {
            return new Decision(Action.GROUP, now.plusSeconds(s.burstWindowSeconds()), "BURST");
        }
        return Decision.now();
    }

    public static boolean inQuietHours(NotifySettings s, Instant now) {
        int start = s.quietStartHour();
        int end = s.quietEndHour();
        if (start == end) {
            return false;
        }
        int hour = ZonedDateTime.ofInstant(now, zone(s)).getHour();
        return start < end ? hour >= start && hour < end : hour >= start || hour < end;
    }

    /** The next instant the quiet hours are over, in the configured time zone. */
    public static Instant quietEnd(NotifySettings s, Instant now) {
        ZonedDateTime local = ZonedDateTime.ofInstant(now, zone(s));
        ZonedDateTime end = local.truncatedTo(ChronoUnit.DAYS).plusHours(s.quietEndHour());
        if (!end.isAfter(local)) {
            end = end.plusDays(1);
        }
        return end.toInstant();
    }

    private static ZoneId zone(NotifySettings s) {
        try {
            return ZoneId.of(s.zone());
        } catch (RuntimeException e) {
            return ZoneId.of("Africa/Douala");
        }
    }

    /** Waiting time before the next try: {@code base * 2^(attempt-1)}, at most one hour. */
    public static long backoffSeconds(NotifySettings s, int attempt) {
        long factor = 1L << Math.min(Math.max(attempt - 1, 0), 10);
        return Math.min(3600L, s.backoffSeconds() * factor);
    }
}
