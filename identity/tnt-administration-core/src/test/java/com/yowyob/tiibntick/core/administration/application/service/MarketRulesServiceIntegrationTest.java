package com.yowyob.tiibntick.core.administration.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.yowyob.tiibntick.core.administration.support.PostgisTestDatabase;
import com.yowyob.tiibntick.core.auth.domain.model.MarketRules;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;

/** The Market rules on a real PostGIS: decided defaults (10 %, 7 days), update, journal, refusals (D-372, D-383). */
@Tag("integration")
@DisplayName("Market rules — platform commission and quote expiry")
class MarketRulesServiceIntegrationTest {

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

    private MarketRulesService service() {
        return new MarketRulesService(client, journal);
    }

    @Test
    void aTenantWithoutARowPaysTenPercentAndQuotesExpireAfterSevenDays() {
        UUID fresh = UUID.randomUUID();
        assertThat(service().rulesOf(fresh).block(WAIT)).isEqualTo(MarketRules.defaults());
        UUID older = UUID.randomUUID();
        client.sql("INSERT INTO administration.tnt_platform_options (tenant_id) VALUES (:t)").bind("t", older)
                .fetch().rowsUpdated().block(WAIT);
        MarketRules read = service().current(older).block(WAIT);
        assertThat(read.commissionRate()).isEqualByComparingTo("0.10");
        assertThat(read.quoteExpiryDays()).isEqualTo(7);
    }

    @Test
    void updatingChangesOnlyWhatIsGivenJournalsItAndLeavesTheOtherRulesAlone() {
        UUID tenant = UUID.randomUUID();
        var service = service();
        service.rulesOf(tenant).block(WAIT);                                          // warms the cache
        new ParcelRulesService(client, journal)
                .update(tenant, new BigDecimal("700"), "XAF", "Seen in the field", admin).block(WAIT);

        MarketRules after = service.update(tenant, new BigDecimal("0.07"), null, "Launch offer", admin).block(WAIT);

        assertThat(after.commissionRate()).isEqualByComparingTo("0.0700");
        assertThat(after.quoteExpiryDays()).isEqualTo(7);
        assertThat(service.rulesOf(tenant).block(WAIT).commissionRate()).isEqualByComparingTo("0.07");
        assertThat(service.update(tenant, null, 14, "Longer quotes", admin).block(WAIT).commissionRate())
                .isEqualByComparingTo("0.07");
        assertThat(new ParcelRulesService(client, journal).current(tenant).block(WAIT).recipientChangeFee())
                .isEqualByComparingTo("700");
        var rows = journal.search(admin, MarketRulesService.ACTION, null, tenant.toString(), null, null, 0, 10)
                .block(WAIT);
        assertThat(rows).hasSize(2);
    }

    @Test
    void refusalsWriteNothing() {
        UUID tenant = UUID.randomUUID();
        var service = service();
        assertThatThrownBy(() -> service.update(tenant, new BigDecimal("0.1"), 7, " ", admin).block(WAIT))
                .isInstanceOf(MarketRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, new BigDecimal("-0.01"), 7, "why not", admin).block(WAIT))
                .isInstanceOf(MarketRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, new BigDecimal("0.51"), 7, "why not", admin).block(WAIT))
                .isInstanceOf(MarketRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, new BigDecimal("0.1"), 0, "why not", admin).block(WAIT))
                .isInstanceOf(MarketRulesService.InvalidRulesException.class);
        assertThatThrownBy(() -> service.update(tenant, new BigDecimal("0.1"), 91, "why not", admin).block(WAIT))
                .isInstanceOf(MarketRulesService.InvalidRulesException.class);
        assertThat(service.current(tenant).block(WAIT)).isEqualTo(MarketRules.defaults());
    }
}
