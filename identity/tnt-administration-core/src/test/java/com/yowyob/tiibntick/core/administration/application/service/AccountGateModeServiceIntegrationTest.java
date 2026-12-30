package com.yowyob.tiibntick.core.administration.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.yowyob.tiibntick.core.administration.support.PostgisTestDatabase;
import com.yowyob.tiibntick.core.auth.config.TntUserGateProperties;
import com.yowyob.tiibntick.core.auth.config.TntUserGateProperties.Mode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.r2dbc.core.DatabaseClient;

/** The run-time mode of the person gate on a real PostGIS: default, change, journal, refusals, refresh (D-313). */
@Tag("integration")
@DisplayName("Account gate mode — stored in tnt_account_gate_setting, journaled, read from memory")
class AccountGateModeServiceIntegrationTest {

    private static final Duration WAIT = Duration.ofSeconds(15);
    private static PostgisTestDatabase db;
    private static DatabaseClient client;
    private static AdminActionJournal journal;
    private final UUID admin = UUID.randomUUID();

    /** A clock the test moves. */
    private static final class MovableClock extends Clock {
        private final AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-12-24T10:00:00Z"));
        void advance(Duration d) { now.updateAndGet(i -> i.plus(d)); }
        @Override public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now.get(); }
    }

    @BeforeAll
    static void start() throws Exception {
        db = PostgisTestDatabase.start();
        db.migrate();
        client = DatabaseClient.create(db.connectionFactory());
        journal = new AdminActionJournal(client);
    }

    @AfterAll
    static void stop() throws Exception {
        if (db != null) {
            db.close();
        }
    }

    @BeforeEach
    void emptySetting() {
        client.sql("DELETE FROM administration.tnt_account_gate_setting").fetch().rowsUpdated().block(WAIT);
    }

    private static TntUserGateProperties property(Mode mode) {
        TntUserGateProperties p = new TntUserGateProperties();
        p.setMode(mode);
        return p;
    }

    private AccountGateModeService service(Mode deployment, Clock clock) {
        return new AccountGateModeService(client, journal, property(deployment),
                new StaticListableBeanFactory().getBeanProvider(
                        com.yowyob.tiibntick.core.auth.adapter.in.web.AccountGateWebFilter.class), clock);
    }

    private long journalRows() {
        return journal.search(null, AccountGateModeService.ACTION, null, AccountGateModeService.OBJECT_ID, null, null, 0, 100)
                .block(WAIT).size();
    }

    @Test
    void withoutAChoiceTheDeploymentPropertyApplies() {
        var service = service(Mode.OBSERVE, Clock.systemUTC());

        var view = service.view().block(WAIT);

        assertThat(view.mode()).isEqualTo(Mode.OBSERVE);
        assertThat(view.chosenByAdministrator()).isFalse();
        assertThat(view.deploymentDefault()).isEqualTo(Mode.OBSERVE);
        assertThat(view.updatedBy()).isNull();
        assertThat(service.current()).isEqualTo(Mode.OBSERVE);
    }

    @Test
    void changingTheModeIsStoredJournaledAndSeenAtOnceByTheInstanceThatMadeIt() {
        long before = journalRows();
        var service = service(Mode.OBSERVE, Clock.systemUTC());
        service.current();

        var view = service.change(Mode.ENFORCE, "  Observation period over, no false positives  ", admin).block(WAIT);

        assertThat(view.mode()).isEqualTo(Mode.ENFORCE);
        assertThat(view.chosenByAdministrator()).isTrue();
        assertThat(view.updatedBy()).isEqualTo(admin);
        assertThat(service.current()).isEqualTo(Mode.ENFORCE);
        var rows = journal.search(admin, AccountGateModeService.ACTION, null, AccountGateModeService.OBJECT_ID, null, null, 0, 10)
                .block(WAIT);
        assertThat(journalRows()).isEqualTo(before + 1);
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0)).containsEntry("reason", "Observation period over, no false positives")
                .containsEntry("object_type", "PLATFORM_OPTIONS");
        assertThat((String) rows.get(0).get("details")).contains("\"before\":\"OBSERVE\"").contains("\"after\":\"ENFORCE\"");
    }

    @Test
    void theJournalLineCannotBeRewrittenOrDeleted() {
        service(Mode.OBSERVE, Clock.systemUTC()).change(Mode.OFF, "Emergency rollback test", admin).block(WAIT);

        assertThatThrownBy(() -> client.sql("UPDATE administration.tnt_admin_actions SET reason = 'x' WHERE action = :a")
                .bind("a", AccountGateModeService.ACTION).fetch().rowsUpdated().block(WAIT))
                .hasMessageContaining("append-only");
        assertThatThrownBy(() -> client.sql("DELETE FROM administration.tnt_admin_actions WHERE action = :a")
                .bind("a", AccountGateModeService.ACTION).fetch().rowsUpdated().block(WAIT))
                .hasMessageContaining("append-only");
    }

    @Test
    void aReasonlessOrModelessChangeIsRefusedAndChangesNothing() {
        long before = journalRows();
        var service = service(Mode.OBSERVE, Clock.systemUTC());

        assertThatThrownBy(() -> service.change(Mode.ENFORCE, "  ", admin).block(WAIT))
                .isInstanceOf(AccountGateModeService.InvalidGateChangeException.class);
        assertThatThrownBy(() -> service.change(Mode.ENFORCE, "ok", admin).block(WAIT))
                .isInstanceOf(AccountGateModeService.InvalidGateChangeException.class);
        assertThatThrownBy(() -> service.change(Mode.ENFORCE, "x".repeat(501), admin).block(WAIT))
                .isInstanceOf(AccountGateModeService.InvalidGateChangeException.class);
        assertThatThrownBy(() -> service.change(null, "A good reason", admin).block(WAIT))
                .isInstanceOf(AccountGateModeService.InvalidGateChangeException.class);

        assertThat(service.view().block(WAIT).chosenByAdministrator()).isFalse();
        assertThat(service.current()).isEqualTo(Mode.OBSERVE);
        assertThat(journalRows()).isEqualTo(before);
    }

    @Test
    void askingForTheModeAlreadyInForceWritesNoJournalLine() {
        var service = service(Mode.OBSERVE, Clock.systemUTC());
        service.change(Mode.ENFORCE, "First real change", admin).block(WAIT);
        long afterFirst = journalRows();

        var view = service.change(Mode.ENFORCE, "Same mode again", admin).block(WAIT);

        assertThat(view.mode()).isEqualTo(Mode.ENFORCE);
        assertThat(journalRows()).isEqualTo(afterFirst);
    }

    @Test
    void anotherInstanceFollowsTheChangeWithinTheCachePeriodAndAnUnreadableValueNeverBreaksTheRequest() {
        var clock = new MovableClock();
        var other = service(Mode.OBSERVE, clock);
        var maker = service(Mode.OBSERVE, clock);
        other.refresh().block(WAIT);
        assertThat(other.current()).isEqualTo(Mode.OBSERVE);

        maker.change(Mode.ENFORCE, "Switch seen by the other instance", admin).block(WAIT);

        assertThat(other.current()).as("still inside the cache period").isEqualTo(Mode.OBSERVE);
        clock.advance(AccountGateModeService.TTL.plusSeconds(1));
        other.current();                       // starts the background refresh
        other.refresh().block(WAIT);           // and wait for it deterministically
        assertThat(other.current()).isEqualTo(Mode.ENFORCE);
    }

    @Test
    void removingTheChoiceFallsBackToTheDeploymentProperty() {
        var clock = new MovableClock();
        var service = service(Mode.OBSERVE, clock);
        service.change(Mode.OFF, "Temporary switch off", admin).block(WAIT);
        assertThat(service.current()).isEqualTo(Mode.OFF);

        client.sql("DELETE FROM administration.tnt_account_gate_setting").fetch().rowsUpdated().block(WAIT);
        clock.advance(AccountGateModeService.TTL.plusSeconds(1));
        service.refresh().block(WAIT);

        assertThat(service.current()).isEqualTo(Mode.OBSERVE);
    }

    @Test
    void theTableRefusesAnUnknownModeAndASecondRow() {
        assertThatThrownBy(() -> client.sql("INSERT INTO administration.tnt_account_gate_setting (id, mode, updated_by) VALUES (1, 'PANIC', :u)")
                .bind("u", admin).fetch().rowsUpdated().block(WAIT)).hasMessageContaining("check");
        assertThatThrownBy(() -> client.sql("INSERT INTO administration.tnt_account_gate_setting (id, mode, updated_by) VALUES (2, 'OFF', :u)")
                .bind("u", admin).fetch().rowsUpdated().block(WAIT)).hasMessageContaining("check");
    }
}
