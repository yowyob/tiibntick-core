package com.yowyob.tiibntick.core.administration.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.yowyob.tiibntick.core.administration.support.PostgisTestDatabase;
import com.yowyob.tiibntick.core.auth.domain.model.HandoverCodeRules;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;

/** The handover-code limits on a real PostGIS: decided defaults, update, journal, refusals (D-269). */
@Tag("integration")
@DisplayName("Handover-code limits — stored in tnt_platform_options")
class HandoverRulesServiceIntegrationTest {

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

    private HandoverRulesService service() {
        return new HandoverRulesService(client, journal);
    }

    @Test
    void aTenantWithoutARowGetsFiveAttemptsFifteenMinutesAndAlertAtTen() {
        HandoverCodeRules r = service().rulesOf(UUID.randomUUID()).block(WAIT);

        assertThat(r).isEqualTo(new HandoverCodeRules(5, 15, 10));
        assertThat(r).isEqualTo(HandoverCodeRules.defaults());
    }

    @Test
    void anExistingRowFromBeforeTheColumnsKeepsTheDefaults() {
        UUID tenant = UUID.randomUUID();
        client.sql("INSERT INTO administration.tnt_platform_options (tenant_id) VALUES (:t)").bind("t", tenant)
                .fetch().rowsUpdated().block(WAIT);

        assertThat(service().current(tenant).block(WAIT)).isEqualTo(HandoverCodeRules.defaults());
    }

    @Test
    void updatingWritesTheLimitsJournalsTheChangeAndTheNextReadSeesIt() {
        UUID tenant = UUID.randomUUID();
        var service = service();
        service.rulesOf(tenant).block(WAIT);                                      // warms the cache

        HandoverCodeRules after = service.update(tenant, 4, 30, 12, "Guessing attempts seen at the hubs", admin).block(WAIT);

        assertThat(after).isEqualTo(new HandoverCodeRules(4, 30, 12));
        assertThat(service.rulesOf(tenant).block(WAIT)).isEqualTo(after);
        var rows = journal.search(admin, HandoverRulesService.ACTION, null, tenant.toString(), null, null, 0, 10).block(WAIT);
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0)).containsEntry("reason", "Guessing attempts seen at the hubs");
    }

    @Test
    void changingTheHandoverLimitsLeavesTheIdentitySwitchesAlone() {
        UUID tenant = UUID.randomUUID();
        var identity = new IdentityRulesService(client, journal,
                new org.springframework.beans.factory.support.StaticListableBeanFactory()
                        .getBeanProvider(com.yowyob.tiibntick.core.auth.application.port.out.IIdentityVerificationStats.class));
        identity.update(tenant, true, null, false, true, "Identity switches first", admin).block(WAIT);

        service().update(tenant, 6, 20, 15, "Then the handover limits", admin).block(WAIT);

        var rules = identity.current(tenant).block(WAIT);
        assertThat(rules.delivery()).isTrue();
        assertThat(rules.withdrawal()).isFalse();
        assertThat(service().current(tenant).block(WAIT)).isEqualTo(new HandoverCodeRules(6, 20, 15));
    }

    @Test
    void outOfRangeOrReasonlessChangesAreRefusedAndChangeNothing() {
        UUID tenant = UUID.randomUUID();
        var service = service();

        assertThatThrownBy(() -> service.update(tenant, 5, 15, 10, " ", admin).block(WAIT)).isInstanceOf(HandoverRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, 2, 15, 10, "too few", admin).block(WAIT)).isInstanceOf(HandoverRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, 11, 15, 20, "too many", admin).block(WAIT)).isInstanceOf(HandoverRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, 5, 4, 10, "block too short", admin).block(WAIT)).isInstanceOf(HandoverRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, 5, 1441, 10, "block too long", admin).block(WAIT)).isInstanceOf(HandoverRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, 8, 15, 6, "alert below attempts", admin).block(WAIT)).isInstanceOf(HandoverRulesService.InvalidRulesException.class);

        assertThat(service.current(tenant).block(WAIT)).isEqualTo(HandoverCodeRules.defaults());
        assertThat(journal.search(admin, HandoverRulesService.ACTION, null, tenant.toString(), null, null, 0, 10).block(WAIT)).isEmpty();
    }
}
