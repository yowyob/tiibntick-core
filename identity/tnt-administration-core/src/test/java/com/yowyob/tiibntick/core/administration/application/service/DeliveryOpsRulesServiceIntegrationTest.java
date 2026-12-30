package com.yowyob.tiibntick.core.administration.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.yowyob.tiibntick.core.administration.support.PostgisTestDatabase;
import com.yowyob.tiibntick.core.auth.domain.model.DeliveryOpsRules;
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

/** The delivery operating rules on a real PostGIS: decided defaults, update, journal, refusals, other settings untouched. */
@Tag("integration")
@DisplayName("Delivery operating rules — proof, matching cap, indemnity ceiling, identity threshold")
class DeliveryOpsRulesServiceIntegrationTest {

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

    private DeliveryOpsRulesService service() {
        return new DeliveryOpsRulesService(client, journal);
    }

    @Test
    void aTenantWithoutARowGetsTheDecidedDefaultsAndAnOlderRowKeepsThem() {
        assertThat(service().deliveryOpsRulesOf(UUID.randomUUID()).block(WAIT)).isEqualTo(DeliveryOpsRules.defaults());
        UUID older = UUID.randomUUID();
        client.sql("INSERT INTO administration.tnt_platform_options (tenant_id) VALUES (:t)").bind("t", older)
                .fetch().rowsUpdated().block(WAIT);
        DeliveryOpsRules read = service().current(older).block(WAIT);
        assertThat(read.proofRequired()).isFalse();
        assertThat(read.matchingMaxNotified()).isEqualTo(10);
        assertThat(read.compensationCap()).isEqualByComparingTo("50000");
        assertThat(read.identityThreshold()).isEqualByComparingTo("100000");
        assertThat(read.currency()).isEqualTo("XAF");
    }

    @Test
    void updatingWritesJournalsAndTheNextReadSeesItWithoutTouchingTheParcelRules() {
        UUID tenant = UUID.randomUUID();
        var service = service();
        service.deliveryOpsRulesOf(tenant).block(WAIT);                           // warms the cache
        new ParcelRulesService(client, journal).update(tenant, new BigDecimal("700"), "XAF", "Fee", admin).block(WAIT);

        DeliveryOpsRules after = service.update(tenant,
                new DeliveryOpsRules(true, 5, new BigDecimal("80000"), new BigDecimal("150000"), " xof "),
                "Pilot with proofs", admin).block(WAIT);

        assertThat(after.proofRequired()).isTrue();
        assertThat(after.currency()).isEqualTo("XOF");
        DeliveryOpsRules seen = service.deliveryOpsRulesOf(tenant).block(WAIT);
        assertThat(seen.matchingMaxNotified()).isEqualTo(5);
        assertThat(seen.compensationCap()).isEqualByComparingTo("80000");
        assertThat(new ParcelRulesService(client, journal).current(tenant).block(WAIT).recipientChangeFee())
                .isEqualByComparingTo("700");
        var rows = journal.search(admin, DeliveryOpsRulesService.ACTION, null, tenant.toString(), null, null, 0, 10)
                .block(WAIT);
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0)).containsEntry("reason", "Pilot with proofs");
        // the parcel rules update keeps these rules
        new ParcelRulesService(client, journal).update(tenant, new BigDecimal("800"), "XAF", "Fee again", admin).block(WAIT);
        assertThat(service.current(tenant).block(WAIT)).isEqualTo(
                new DeliveryOpsRules(true, 5, new BigDecimal("80000.00"), new BigDecimal("150000.00"), "XOF"));
    }

    @Test
    void refusalsWriteNothing() {
        UUID tenant = UUID.randomUUID();
        var service = service();
        var ok = new DeliveryOpsRules(false, 10, new BigDecimal("50000"), new BigDecimal("100000"), "XAF");
        assertThatThrownBy(() -> service.update(tenant, ok, " ", admin).block(WAIT))
                .isInstanceOf(DeliveryOpsRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, new DeliveryOpsRules(false, 0, ok.compensationCap(),
                ok.identityThreshold(), "XAF"), "why not", admin).block(WAIT))
                .isInstanceOf(DeliveryOpsRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, new DeliveryOpsRules(false, 201, ok.compensationCap(),
                ok.identityThreshold(), "XAF"), "why not", admin).block(WAIT))
                .isInstanceOf(DeliveryOpsRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, new DeliveryOpsRules(false, 10, new BigDecimal("-1"),
                ok.identityThreshold(), "XAF"), "why not", admin).block(WAIT))
                .isInstanceOf(DeliveryOpsRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, new DeliveryOpsRules(false, 10, ok.compensationCap(),
                null, "XAF"), "why not", admin).block(WAIT))
                .isInstanceOf(DeliveryOpsRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, new DeliveryOpsRules(false, 10, ok.compensationCap(),
                ok.identityThreshold(), "12"), "why not", admin).block(WAIT))
                .isInstanceOf(DeliveryOpsRulesService.InvalidRulesException.class);
        assertThat(service.current(tenant).block(WAIT)).isEqualTo(DeliveryOpsRules.defaults());
    }

    @Test
    void theIndemnityCeilingIsTheSmallerOfTheDeclaredValueAndThePlatformCap() {
        DeliveryOpsRules rules = DeliveryOpsRules.defaults();
        assertThat(rules.indemnityCeiling(null)).isEqualByComparingTo("50000");
        assertThat(rules.indemnityCeiling(new BigDecimal("20000"))).isEqualByComparingTo("20000");
        assertThat(rules.indemnityCeiling(new BigDecimal("900000"))).isEqualByComparingTo("50000");
        assertThat(rules.needsIdentity(new BigDecimal("100000"))).isFalse();
        assertThat(rules.needsIdentity(new BigDecimal("100001"))).isTrue();
        assertThat(rules.needsIdentity(null)).isFalse();
        assertThat(ParcelRules.defaults().recipientChangeFee()).isEqualByComparingTo("500");
    }
}
