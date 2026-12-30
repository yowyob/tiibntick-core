package com.yowyob.tiibntick.core.geo.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.yowyob.tiibntick.core.geo.domain.model.RelayCalendar.Check;
import com.yowyob.tiibntick.core.geo.domain.model.RelayCalendar.Closure;
import com.yowyob.tiibntick.core.geo.domain.model.RelayCalendar.Interval;
import com.yowyob.tiibntick.core.geo.domain.model.RelayCalendar.Schedule;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** D-374: weekly hours, closures and holidays, in the timezone of the relay. */
class RelayCalendarTest {

    static final UUID RELAY = UUID.randomUUID();

    // Douala is UTC+1 all year. Monday 2026-12-21 is a working day, Sunday 2026-12-27 is closed.
    static Schedule weekdays() {
        List<Interval> hours = new java.util.ArrayList<>();
        for (int d = 1; d <= 5; d++) {
            hours.add(new Interval(d, 8 * 60, 12 * 60));
            hours.add(new Interval(d, 14 * 60, 18 * 60));
        }
        hours.add(new Interval(6, 9 * 60, 13 * 60));
        return new Schedule(RELAY, "Africa/Douala", hours);
    }

    private static Instant douala(String localIso) {
        return java.time.LocalDateTime.parse(localIso).atZone(java.time.ZoneId.of("Africa/Douala")).toInstant();
    }

    @Test
    void aRelayWithoutHoursIsAlwaysOpen() {
        assertThat(RelayCalendar.check(null, List.of(), Instant.parse("2026-12-27T03:00:00Z")).open()).isTrue();
        assertThat(RelayCalendar.check(new Schedule(RELAY, "UTC", List.of()), List.of(), Instant.now()).open()).isTrue();
    }

    @Test
    void openInsideAnIntervalClosedOutsideWithTheNextOpening() {
        assertThat(RelayCalendar.check(weekdays(), List.of(), douala("2026-12-21T09:30:00")).open()).isTrue();
        Check lunch = RelayCalendar.check(weekdays(), List.of(), douala("2026-12-21T12:30:00"));
        assertThat(lunch.open()).isFalse();
        assertThat(lunch.closedBecause()).isEqualTo("OUTSIDE_HOURS");
        assertThat(lunch.nextOpening()).isEqualTo(douala("2026-12-21T14:00:00"));
        // the closing minute itself is closed, the opening minute is open
        assertThat(RelayCalendar.check(weekdays(), List.of(), douala("2026-12-21T12:00:00")).open()).isFalse();
        assertThat(RelayCalendar.check(weekdays(), List.of(), douala("2026-12-21T14:00:00")).open()).isTrue();
    }

    @Test
    void theTimezoneOfTheRelayDecidesNotTheServer() {
        // 07:30 UTC on Monday is 08:30 in Douala (open) but 02:30 in New York
        Instant at = Instant.parse("2026-12-21T07:30:00Z");
        assertThat(RelayCalendar.check(weekdays(), List.of(), at).open()).isTrue();
        Schedule newYork = new Schedule(RELAY, "America/New_York", weekdays().intervals());
        assertThat(RelayCalendar.check(newYork, List.of(), at).open()).isFalse();
    }

    @Test
    void sundayIsClosedAndTheNextOpeningIsMondayMorning() {
        Check c = RelayCalendar.check(weekdays(), List.of(), douala("2026-12-27T10:00:00"));
        assertThat(c.open()).isFalse();
        assertThat(c.nextOpening()).isEqualTo(douala("2026-12-28T08:00:00"));
    }

    @Test
    void aClosureOfTheRelayClosesTheWholeDayEvenWithoutHours() {
        Closure holiday = new Closure(UUID.randomUUID(), RELAY, LocalDate.of(2026, 12, 22), LocalDate.of(2026, 12, 23),
                "Works", null);
        Check withHours = RelayCalendar.check(weekdays(), List.of(holiday), douala("2026-12-22T09:00:00"));
        assertThat(withHours.open()).isFalse();
        assertThat(withHours.closedBecause()).isEqualTo("CLOSURE");
        assertThat(withHours.nextOpening()).isEqualTo(douala("2026-12-24T08:00:00"));

        Check noHours = RelayCalendar.check(null, List.of(holiday), Instant.parse("2026-12-22T09:00:00Z"));
        assertThat(noHours.open()).isFalse();
        assertThat(noHours.nextOpening()).isEqualTo(Instant.parse("2026-12-24T00:00:00Z"));
    }

    @Test
    void aPlatformHolidayClosesTheRelaysThatDeclaredHoursOnly() {
        Closure holiday = new Closure(UUID.randomUUID(), null, LocalDate.of(2026, 12, 25), LocalDate.of(2026, 12, 25),
                "Christmas", null);
        Check withHours = RelayCalendar.check(weekdays(), List.of(holiday), douala("2026-12-25T09:00:00"));
        assertThat(withHours.open()).isFalse();
        assertThat(withHours.closedBecause()).isEqualTo("HOLIDAY");
        assertThat(withHours.nextOpening()).isEqualTo(douala("2026-12-26T09:00:00"));
        assertThat(RelayCalendar.check(null, List.of(holiday), Instant.parse("2026-12-25T09:00:00Z")).open()).isTrue();
    }

    @Test
    void invalidHoursAreRefused() {
        assertThatThrownBy(() -> new Interval(0, 60, 120)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Interval(1, 600, 600)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Interval(1, 600, 1441)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Schedule(RELAY, "Not/AZone", List.of())).isInstanceOf(RuntimeException.class);
        assertThat(new Interval(1, 0, 1440).closesAt()).isEqualTo(1440);
    }
}
