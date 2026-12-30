package com.yowyob.tiibntick.core.administration.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.yowyob.tiibntick.core.administration.support.PostgisTestDatabase;
import com.yowyob.tiibntick.core.auth.domain.model.HandoverCodeRules;
import com.yowyob.tiibntick.core.auth.domain.model.DestinationChangeRules;
import com.yowyob.tiibntick.core.auth.domain.model.ParcelRules;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;

/** The parcel rules on a real PostGIS: decided default, update, journal, refusals, and the other limits left alone (D-315). */
@Tag("integration")
@DisplayName("Parcel rules — fee when the recipient changes after the pickup")
class ParcelRulesServiceIntegrationTest {

    private static final Duration WAIT = Duration.ofSeconds(15);
    private static PostgisTestDatabase db;
    private static DatabaseClient client;
    private static AdminActionJournal journal;
    private final UUID admin = UUID.randomUUID();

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

    private ParcelRulesService service() {
        return new ParcelRulesService(client, journal);
    }

    @Test
    void aTenantWithoutARowPays500XafAndAnOlderRowKeepsThatDefault() {
        UUID fresh = UUID.randomUUID();
        assertThat(service().rulesOf(fresh).block(WAIT)).isEqualTo(ParcelRules.defaults());
        UUID older = UUID.randomUUID();
        client.sql("INSERT INTO administration.tnt_platform_options (tenant_id) VALUES (:t)").bind("t", older)
                .fetch().rowsUpdated().block(WAIT);
        ParcelRules read = service().current(older).block(WAIT);
        assertThat(read.recipientChangeFee()).isEqualByComparingTo("500");
        assertThat(read.currency()).isEqualTo("XAF");
        assertThat(read.firstEarlyReminderDay()).isEqualTo(1);
        assertThat(read.secondEarlyReminderDay()).isEqualTo(4);
    }

    @Test
    void theRemindersAtTheRelayAreSetInDaysAndLeftAloneWhenTheFeeChanges() {
        UUID tenant = UUID.randomUUID();
        var service = service();
        ParcelRules after = service.update(tenant, new BigDecimal("500"), "XAF", 2, 5, "Slower pace", admin).block(WAIT);
        assertThat(after.firstEarlyReminderDay()).isEqualTo(2);
        assertThat(after.secondEarlyReminderDay()).isEqualTo(5);
        assertThat(service.rulesOf(tenant).block(WAIT).secondEarlyReminderDay()).isEqualTo(5);
        // changing the fee alone keeps the reminders
        ParcelRules fee = service.update(tenant, new BigDecimal("600"), "XAF", "Fee only", admin).block(WAIT);
        assertThat(fee.firstEarlyReminderDay()).isEqualTo(2);
        assertThat(fee.secondEarlyReminderDay()).isEqualTo(5);
        // 0 switches one off; the order is checked when both are on; the range is 0..59
        assertThat(service.update(tenant, new BigDecimal("600"), "XAF", 0, 3, "No first one", admin).block(WAIT)
                .firstEarlyReminderDay()).isZero();
        assertThatThrownBy(() -> service.update(tenant, new BigDecimal("600"), "XAF", 4, 4, "same day", admin).block(WAIT))
                .isInstanceOf(ParcelRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, new BigDecimal("600"), "XAF", 1, 60, "too late", admin).block(WAIT))
                .isInstanceOf(ParcelRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, new BigDecimal("600"), "XAF", -1, 3, "negative", admin).block(WAIT))
                .isInstanceOf(ParcelRulesService.InvalidRulesException.class);
        assertThat(service.current(tenant).block(WAIT).secondEarlyReminderDay()).isEqualTo(3);
    }

    @Test
    void updatingWritesTheFeeJournalsItAndTheNextReadSeesItWithoutTouchingTheHandoverLimits() {
        UUID tenant = UUID.randomUUID();
        var service = service();
        service.rulesOf(tenant).block(WAIT);                                      // warms the cache
        new HandoverRulesService(client, journal).update(tenant, 4, 30, 12, "Seen at the hubs", admin).block(WAIT);

        ParcelRules after = service.update(tenant, new BigDecimal("750"), " xaf ", "Cost of a second trip", admin).block(WAIT);

        assertThat(after.recipientChangeFee()).isEqualByComparingTo("750");
        assertThat(after.currency()).isEqualTo("XAF");
        assertThat(service.rulesOf(tenant).block(WAIT).recipientChangeFee()).isEqualByComparingTo("750");
        assertThat(new HandoverRulesService(client, journal).current(tenant).block(WAIT))
                .isEqualTo(new HandoverCodeRules(4, 30, 12));
        var rows = journal.search(admin, ParcelRulesService.ACTION, null, tenant.toString(), null, null, 0, 10).block(WAIT);
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0)).containsEntry("reason", "Cost of a second trip");
    }

    @Test
    void refusalsWriteNothing() {
        UUID tenant = UUID.randomUUID();
        var service = service();
        assertThatThrownBy(() -> service.update(tenant, new BigDecimal("100"), "XAF", " ", admin).block(WAIT))
                .isInstanceOf(ParcelRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, new BigDecimal("-1"), "XAF", "why not", admin).block(WAIT))
                .isInstanceOf(ParcelRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, null, "XAF", "why not", admin).block(WAIT))
                .isInstanceOf(ParcelRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, new BigDecimal("100"), "12", "why not", admin).block(WAIT))
                .isInstanceOf(ParcelRulesService.InvalidRulesException.class);
        assertThat(service.current(tenant).block(WAIT)).isEqualTo(ParcelRules.defaults());
    }

    @Test
    void theFeeOfAChangeOfPlaceIsSetByTheAdministratorWithinItsRangesAndJournaled() {
        UUID tenant = UUID.randomUUID();
        var service = service();
        assertThat(service.destinationChangeRulesOf(tenant).block(WAIT)).isEqualTo(DestinationChangeRules.defaults());
        var wanted = new DestinationChangeRules(25, new BigDecimal("1.5"), new BigDecimal("300"), 45);
        DestinationChangeRules after = service.updateDestination(tenant, wanted, "Roads are slow in the rain", admin).block(WAIT);
        assertThat(after).isEqualTo(new DestinationChangeRules(25, new BigDecimal("1.50"), new BigDecimal("300.00"), 45));
        assertThat(service.destinationChangeRulesOf(tenant).block(WAIT).consentMinutes()).isEqualTo(45);
        // the other rules of the table are left alone
        assertThat(service.current(tenant).block(WAIT).recipientChangeFee()).isEqualByComparingTo("500");
        var rows = journal.search(admin, ParcelRulesService.DESTINATION_ACTION, null, tenant.toString(), null, null, 0, 10).block(WAIT);
        assertThat(rows).hasSize(1);
        for (var bad : java.util.List.of(
                new DestinationChangeRules(4, new BigDecimal("2"), new BigDecimal("100"), 30),
                new DestinationChangeRules(30, new BigDecimal("0.9"), new BigDecimal("100"), 30),
                new DestinationChangeRules(30, new BigDecimal("2"), new BigDecimal("-1"), 30),
                new DestinationChangeRules(30, new BigDecimal("2"), new BigDecimal("100"), 4))) {
            assertThatThrownBy(() -> service.updateDestination(tenant, bad, "why not", admin).block(WAIT))
                    .isInstanceOf(ParcelRulesService.InvalidRulesException.class);
        }
        assertThatThrownBy(() -> service.updateDestination(tenant, wanted, " ", admin).block(WAIT))
                .isInstanceOf(ParcelRulesService.InvalidRulesException.class);
        assertThat(service.currentDestination(tenant).block(WAIT).referenceSpeedKmh()).isEqualTo(25);
    }
}
