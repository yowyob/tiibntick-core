package com.yowyob.tiibntick.core.geo.domain.model;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Opening calendar of a relay (D-374): weekly hours in the timezone of the relay, closures and holidays by day.
 * A relay without declared hours is always open (nothing changes for the relays that never filled them in), except on
 * its own closures. A platform-wide holiday ({@code relayId == null}) closes the relays that declared hours.
 */
public final class RelayCalendar {

    private RelayCalendar() { }

    /** Hours of one day of the week, in minutes since the local midnight ({@code closesAt} up to 1440). */
    public record Interval(int dayOfWeek, int opensAt, int closesAt) {
        public Interval {
            if (dayOfWeek < 1 || dayOfWeek > 7) {
                throw new IllegalArgumentException("dayOfWeek must be between 1 (Monday) and 7 (Sunday)");
            }
            if (opensAt < 0 || closesAt > 1440 || opensAt >= closesAt) {
                throw new IllegalArgumentException("Hours must satisfy 0 <= opensAt < closesAt <= 1440 minutes");
            }
        }
    }

    public record Schedule(UUID relayId, String timezone, List<Interval> intervals) {
        public Schedule {
            ZoneId.of(timezone);
            intervals = intervals == null ? List.of() : List.copyOf(intervals);
        }
    }

    /** Closure of whole days, both bounds included, in the timezone of the relay. {@code relayId == null}: holiday. */
    public record Closure(UUID id, UUID relayId, LocalDate startsOn, LocalDate endsOn, String label, String reason) {
        boolean covers(LocalDate day) {
            return !day.isBefore(startsOn) && !day.isAfter(endsOn);
        }
    }

    /** {@code closedBecause}: {@code OUTSIDE_HOURS}, {@code CLOSURE} or {@code HOLIDAY}; null when open. */
    public record Check(boolean open, Instant nextOpening, String closedBecause) {
        public static Check opened() {
            return new Check(true, null, null);
        }
    }

    private static final int HORIZON_DAYS = 60;

    public static Check check(Schedule schedule, List<Closure> closures, Instant at) {
        ZoneId zone = schedule != null ? ZoneId.of(schedule.timezone()) : ZoneOffset.UTC;
        ZonedDateTime now = at.atZone(zone);
        LocalDate today = now.toLocalDate();
        boolean hasHours = schedule != null && !schedule.intervals().isEmpty();

        String dayClosure = closedBy(closures, today, hasHours);
        if (dayClosure != null) {
            return new Check(false, nextOpening(schedule, closures, zone, at, hasHours), dayClosure);
        }
        if (!hasHours) {
            return Check.opened();
        }
        int minute = now.getHour() * 60 + now.getMinute();
        boolean inside = schedule.intervals().stream().anyMatch(i -> i.dayOfWeek() == now.getDayOfWeek().getValue()
                && minute >= i.opensAt() && minute < i.closesAt());
        return inside ? Check.opened()
                : new Check(false, nextOpening(schedule, closures, zone, at, true), "OUTSIDE_HOURS");
    }

    /** Why the whole day is closed, or null. A holiday only closes the relays that declared hours. */
    private static String closedBy(List<Closure> closures, LocalDate day, boolean hasHours) {
        String reason = null;
        for (Closure c : closures) {
            if (!c.covers(day)) {
                continue;
            }
            if (c.relayId() != null) {
                return "CLOSURE";
            }
            if (hasHours) {
                reason = "HOLIDAY";
            }
        }
        return reason;
    }

    private static Instant nextOpening(Schedule schedule, List<Closure> closures, ZoneId zone, Instant at,
                                       boolean hasHours) {
        ZonedDateTime now = at.atZone(zone);
        LocalDate today = now.toLocalDate();
        for (int d = 0; d <= HORIZON_DAYS; d++) {
            LocalDate day = today.plusDays(d);
            if (closedBy(closures, day, hasHours) != null) {
                continue;
            }
            if (!hasHours) {
                // no hours: the relay reopens at the start of the first day that is not closed
                ZonedDateTime start = day.atStartOfDay(zone);
                if (start.toInstant().isAfter(at)) {
                    return start.toInstant();
                }
                continue;
            }
            DayOfWeek dow = day.getDayOfWeek();
            var starts = schedule.intervals().stream().filter(i -> i.dayOfWeek() == dow.getValue())
                    .sorted(Comparator.comparingInt(Interval::opensAt)).toList();
            for (Interval i : starts) {
                ZonedDateTime start = day.atStartOfDay(zone).plusMinutes(i.opensAt());
                if (start.toInstant().isAfter(at)) {
                    return start.toInstant();
                }
            }
        }
        return null;
    }
}
