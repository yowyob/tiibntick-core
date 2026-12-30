package com.yowyob.tiibntick.core.administration.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.yowyob.tiibntick.core.administration.support.PostgisTestDatabase;
import com.yowyob.tiibntick.core.auth.application.port.out.IIdentityVerificationStats;
import com.yowyob.tiibntick.core.auth.domain.model.IdentityRules;
import com.yowyob.tiibntick.core.auth.domain.model.IdentityScope;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;

/** The three identity switches on a real PostGIS: defaults, update, scheduled start, journal and preview (D-262). */
@Tag("integration")
@DisplayName("Identity switches — stored in tnt_platform_options")
class IdentityRulesServiceIntegrationTest {

    private static final Duration WAIT = Duration.ofSeconds(15);
    private static PostgisTestDatabase db;
    private static DatabaseClient client;
    private static AdminActionJournal journal;
    private final UUID admin = UUID.randomUUID();

    private final IIdentityVerificationStats stats = new IIdentityVerificationStats() {
        @Override public Mono<Long> deliverersWithoutVerifiedIdentity(UUID t) { return Mono.just(42L); }
        @Override public Mono<Long> relayOperatorsWithoutVerifiedIdentity(UUID t) { return Mono.just(3L); }
    };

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

    private IdentityRulesService service() {
        var beans = new StaticListableBeanFactory(java.util.Map.of("stats", stats));
        return new IdentityRulesService(client, journal, beans.getBeanProvider(IIdentityVerificationStats.class));
    }

    @Test
    void aTenantWithoutARowGetsTheDecidedDefaults() {
        IdentityRules r = service().rulesOf(UUID.randomUUID()).block(WAIT);

        assertThat(r.delivery()).isFalse();            // verified identity to deliver: off by default
        assertThat(r.deliveryEffectiveAt()).isNull();
        assertThat(r.withdrawal()).isTrue();           // to withdraw money: on by default
        assertThat(r.relayOps()).isTrue();             // to operate a relay point: on by default
        assertThat(r.required(IdentityScope.DELIVERY, Instant.now())).isFalse();
    }

    @Test
    void anExistingTenantRowKeepsTheDefaultsWhenTheColumnsAreNew() {
        UUID tenant = UUID.randomUUID();
        client.sql("INSERT INTO administration.tnt_platform_options (tenant_id) VALUES (:t)").bind("t", tenant)
                .fetch().rowsUpdated().block(WAIT);

        IdentityRules r = service().current(tenant).block(WAIT);

        assertThat(r).isEqualTo(IdentityRules.defaults());
    }

    @Test
    void updatingWritesTheSwitchesJournalsTheChangeAndTheNextReadSeesIt() {
        UUID tenant = UUID.randomUUID();
        var service = service();
        service.rulesOf(tenant).block(WAIT);                                       // warms the cache with the defaults

        IdentityRules after = service.update(tenant, true, null, false, true, "Fraud wave on deliveries", admin).block(WAIT);

        assertThat(after).isEqualTo(new IdentityRules(true, null, false, true));
        assertThat(service.rulesOf(tenant).block(WAIT)).isEqualTo(after);          // the cache was forgotten
        var rows = journal.search(admin, IdentityRulesService.ACTION, null, tenant.toString(), null, null, 0, 10).block(WAIT);
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0)).containsEntry("reason", "Fraud wave on deliveries");
    }

    @Test
    void aStartInTheFutureDelaysTheDeliveryRuleUntilThatDate() {
        UUID tenant = UUID.randomUUID();
        Instant start = Instant.now().plus(Duration.ofDays(14));

        IdentityRules r = service().update(tenant, true, start, true, true, "Leave two weeks to verify", admin).block(WAIT);

        assertThat(r.deliveryEffectiveAt()).isCloseTo(start, org.assertj.core.api.Assertions.within(1, java.time.temporal.ChronoUnit.SECONDS));
        assertThat(r.required(IdentityScope.DELIVERY, Instant.now())).isFalse();
        assertThat(r.required(IdentityScope.DELIVERY, start.plusSeconds(1))).isTrue();
    }

    @Test
    void invalidChangesAreRefusedAndChangeNothing() {
        UUID tenant = UUID.randomUUID();
        var service = service();

        assertThatThrownBy(() -> service.update(tenant, true, null, true, true, " ", admin).block(WAIT))
                .isInstanceOf(IdentityRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, true, Instant.now().minusSeconds(60), true, true, "past date", admin).block(WAIT))
                .isInstanceOf(IdentityRulesService.InvalidRulesException.class);

        assertThat(service.current(tenant).block(WAIT)).isEqualTo(IdentityRules.defaults());
        assertThat(journal.search(admin, IdentityRulesService.ACTION, null, tenant.toString(), null, null, 0, 10).block(WAIT)).isEmpty();
    }

    @Test
    void thePreviewTellsHowManyPeopleTheRuleWouldStop() {
        IdentityRulesService.Preview p = service().preview(UUID.randomUUID()).block(WAIT);

        assertThat(p.deliverersWithoutVerifiedIdentity()).isEqualTo(42L);
        assertThat(p.relayOperatorsWithoutVerifiedIdentity()).isEqualTo(3L);
    }
}
