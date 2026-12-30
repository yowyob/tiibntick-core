package com.yowyob.tiibntick.core.geo.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.yowyob.tiibntick.core.geo.domain.exception.RelayClosedException;
import com.yowyob.tiibntick.core.geo.domain.model.RelayCalendar.Interval;
import io.r2dbc.spi.ConnectionFactories;
import io.r2dbc.spi.ConnectionFactory;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/** D-374 on a real PostGIS database migrated by the geo-core changelog: hours, closures, holidays, override log. */
@Testcontainers
@Tag("integration")
@DisplayName("D-374 — relay opening hours, closures and overrides on PostGIS")
class RelayScheduleServiceIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:18-3.6").asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("tnt_geo_hours_test").withUsername("tnt_test").withPassword("tnt_test_secret");

    static final Duration WAIT = Duration.ofSeconds(15);
    static DatabaseClient db;

    @BeforeAll
    static void migrate() throws Exception {
        try (Connection conn = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(),
                POSTGRES.getPassword())) {
            Database database = DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(conn));
            new Liquibase("db/changelog/tnt-geo-master.yaml", new ClassLoaderResourceAccessor(), database)
                    .update(new Contexts(), new LabelExpression());
        } catch (SQLException e) {
            throw e;
        }
        ConnectionFactory cf = ConnectionFactories.get("r2dbc:postgresql://" + POSTGRES.getUsername() + ":"
                + POSTGRES.getPassword() + "@" + POSTGRES.getHost() + ":"
                + POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT) + "/" + POSTGRES.getDatabaseName());
        db = DatabaseClient.create(cf);
    }

    // Monday 2026-12-21 10:00 in Douala (UTC+1) = 09:00Z; Sunday 2026-12-27 10:00 Douala
    private static RelayScheduleService at(String utcIso) {
        return new RelayScheduleService(db, Clock.fixed(Instant.parse(utcIso), ZoneOffset.UTC));
    }

    private static List<Interval> weekdays() {
        List<Interval> hours = new ArrayList<>();
        for (int d = 1; d <= 5; d++) {
            hours.add(new Interval(d, 8 * 60, 12 * 60));
            hours.add(new Interval(d, 14 * 60, 18 * 60));
        }
        return hours;
    }

    @Test
    void aRelayWithoutHoursIsAlwaysOpen() {
        assertThat(at("2026-12-27T03:00:00Z").check(UUID.randomUUID(), Instant.parse("2026-12-27T03:00:00Z"))
                .block(WAIT).open()).isTrue();
        at("2026-12-27T03:00:00Z").requireOpen(UUID.randomUUID(), "DEPOSIT", null, null).block(WAIT);
    }

    @Test
    void hoursAreSavedReplacedAndEnforcedWithTheNextOpening() {
        UUID relay = UUID.randomUUID();
        RelayScheduleService monday = at("2026-12-21T09:00:00Z");
        monday.saveSchedule(relay, "Africa/Douala", weekdays(), UUID.randomUUID()).block(WAIT);
        assertThat(monday.schedule(relay).block(WAIT).intervals()).hasSize(10);
        monday.requireOpen(relay, "DEPOSIT", null, null).block(WAIT);          // Monday 10:00: open

        RelayScheduleService sunday = at("2026-12-27T09:00:00Z");
        assertThatThrownBy(() -> sunday.requireOpen(relay, "DEPOSIT", null, null).block(WAIT))
                .isInstanceOfSatisfying(RelayClosedException.class, e -> {
                    assertThat(e.closedBecause()).isEqualTo("OUTSIDE_HOURS");
                    assertThat(e.nextOpening()).isEqualTo(Instant.parse("2026-12-28T07:00:00Z"));   // Monday 08:00 Douala
                });

        // replacing the week as a whole: Sunday now open all day
        sunday.saveSchedule(relay, "Africa/Douala", List.of(new Interval(7, 0, 1440)), null).block(WAIT);
        assertThat(sunday.schedule(relay).block(WAIT).intervals()).hasSize(1);
        sunday.requireOpen(relay, "DEPOSIT", null, null).block(WAIT);

        // no hours at all: always open again
        sunday.saveSchedule(relay, null, List.of(), null).block(WAIT);
        assertThat(sunday.schedule(relay).block(WAIT)).isNull();
    }

    @Test
    void anOverrideNeedsARealReasonAndIsLoggedWithItsAuthor() {
        UUID relay = UUID.randomUUID();
        UUID staff = UUID.randomUUID();
        RelayScheduleService sunday = at("2026-12-27T09:00:00Z");
        sunday.saveSchedule(relay, "Africa/Douala", weekdays(), null).block(WAIT);

        assertThatThrownBy(() -> sunday.requireOpen(relay, "WITHDRAWAL", "ok", staff).block(WAIT))
                .isInstanceOf(RelayClosedException.class);
        sunday.requireOpen(relay, "WITHDRAWAL", "Customer travelling, agreed by phone", staff).block(WAIT);

        var row = db.sql("SELECT kind, operation, actor_id, reason FROM tnt_relay_overrides WHERE relay_id = :r")
                .bind("r", relay).map(r -> r.get("kind", String.class) + "|" + r.get("operation", String.class) + "|"
                        + r.get("actor_id", UUID.class) + "|" + r.get("reason", String.class)).all().collectList().block(WAIT);
        assertThat(row).containsExactly("CLOSED|WITHDRAWAL|" + staff + "|Customer travelling, agreed by phone");

        // the journal read by the administration: this relay only, with the author and the reason
        var journal = sunday.overrides(relay, 50).collectList().block(WAIT);
        assertThat(journal).hasSize(1);
        assertThat(journal.get(0).actorId()).isEqualTo(staff);
        assertThat(journal.get(0).reason()).isEqualTo("Customer travelling, agreed by phone");
        assertThat(sunday.overrides(UUID.randomUUID(), 50).collectList().block(WAIT)).isEmpty();
    }

    @Test
    void aClosureOfTheRelayAndAPlatformHolidayCloseTheDay() {
        UUID relay = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        RelayScheduleService monday = at("2026-12-21T09:00:00Z");
        monday.saveSchedule(relay, "Africa/Douala", weekdays(), null).block(WAIT);
        monday.saveSchedule(other, "Africa/Douala", weekdays(), null).block(WAIT);

        monday.addClosure(relay, LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 21), "Works", null, null).block(WAIT);
        var holiday = monday.addClosure(null, LocalDate.of(2026, 12, 22), LocalDate.of(2026, 12, 22), "Day off", "Decree", null)
                .block(WAIT);

        assertThatThrownBy(() -> monday.requireOpen(relay, "DEPOSIT", null, null).block(WAIT))
                .isInstanceOfSatisfying(RelayClosedException.class, e -> assertThat(e.closedBecause()).isEqualTo("CLOSURE"));
        monday.requireOpen(other, "DEPOSIT", null, null).block(WAIT);          // the closure is the relay's own

        RelayScheduleService tuesday = at("2026-12-22T09:00:00Z");
        assertThatThrownBy(() -> tuesday.requireOpen(other, "DEPOSIT", null, null).block(WAIT))
                .isInstanceOfSatisfying(RelayClosedException.class, e -> {
                    assertThat(e.closedBecause()).isEqualTo("HOLIDAY");
                    assertThat(e.nextOpening()).isEqualTo(Instant.parse("2026-12-23T07:00:00Z"));
                });
        assertThat(tuesday.closures(other).collectList().block(WAIT)).extracting(c -> c.label()).contains("Day off");

        assertThat(tuesday.deleteClosure(holiday.id()).block(WAIT)).isTrue();
        assertThat(tuesday.deleteClosure(holiday.id()).block(WAIT)).isFalse();
        tuesday.requireOpen(other, "DEPOSIT", null, null).block(WAIT);
    }

    @Test
    void invalidInputsAreRefused() {
        RelayScheduleService s = at("2026-12-21T09:00:00Z");
        assertThatThrownBy(() -> s.saveSchedule(UUID.randomUUID(), "Not/AZone", weekdays(), null).block(WAIT))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> s.addClosure(null, LocalDate.of(2026, 12, 25), LocalDate.of(2026, 12, 24), null, null, null)
                .block(WAIT)).isInstanceOf(IllegalArgumentException.class);
    }
}
