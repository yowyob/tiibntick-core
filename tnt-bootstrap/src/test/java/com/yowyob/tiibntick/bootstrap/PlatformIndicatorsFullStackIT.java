package com.yowyob.tiibntick.bootstrap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * D-384: the indicators of the platform and the CSV exports for the accountants, on the assembled application: guarded
 * by {@code report:read} / {@code report:export}, computed on the tenant's own rows, bounded in period and size.
 */
@DisplayName("Platform indicators and accounting exports (D-384)")
class PlatformIndicatorsFullStackIT extends RolesFullStackITBase {

    @Autowired DatabaseClient db;

    @Test
    @DisplayName("the routes are for the administration; an inverted period is a 400")
    void guarded() {
        String admin = token(ADMIN);
        String user = token(UUID.randomUUID());
        for (String route : new String[]{"/api/v1/admin/indicators", "/api/v1/admin/exports/invoices.csv?from=2026-01-01&to=2026-01-31",
                "/api/v1/admin/exports/credit-notes.csv?from=2026-01-01&to=2026-01-31",
                "/api/v1/admin/exports/settlements.csv?from=2026-01-01&to=2026-01-31"}) {
            web.get().uri(route).exchange().expectStatus().isUnauthorized();
            web.get().uri(route).headers(h -> h.setBearerAuth(user)).exchange().expectStatus().isForbidden();
            web.get().uri(route).headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk();
        }
        web.get().uri("/api/v1/admin/indicators?from=2026-02-01&to=2026-01-01").headers(h -> h.setBearerAuth(admin))
                .exchange().expectStatus().isBadRequest();
        web.get().uri("/api/v1/admin/indicators?from=2020-01-01&to=2026-01-01").headers(h -> h.setBearerAuth(admin))
                .exchange().expectStatus().isBadRequest();
        web.get().uri("/api/v1/admin/exports/invoices.csv?from=2026-02-01&to=2026-01-01").headers(h -> h.setBearerAuth(admin))
                .exchange().expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("an unpaid settlement shows in the indicators and in the settlements export; the figures have a shape")
    void indicatorsAndExport() {
        String admin = token(ADMIN);
        UUID id = UUID.randomUUID();
        db.sql("INSERT INTO billing.wallet_settlements (id, tenant_id, reference_type, reference_id, payer_user_id, "
                        + "payee_user_id, amount, currency, method, status, commission_rate, commission_amount, "
                        + "commission_status, created_at, updated_at) VALUES (:id, :t, 'DELIVERY', :ref, :payer, :payee, :a, "
                        + "'XAF', 'WALLET_TRANSFER', 'UNPAID', 0.05, 0, 'NONE', NOW(), NOW())")
                .bind("id", id).bind("t", TENANT).bind("ref", UUID.randomUUID()).bind("payer", UUID.randomUUID())
                .bind("payee", UUID.randomUUID()).bind("a", new BigDecimal("7500")).fetch().rowsUpdated().block(WAIT);

        web.get().uri("/api/v1/admin/indicators").headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk()
                .expectBody(MAP).value(b -> {
                    assertThat(b).containsKeys("from", "to", "deliveries", "revenuePaid", "invoicesPaid", "openDebts",
                            "unpaidSettlements", "unpaidSettlementsAmount", "openMoneyCases", "pendingDataRequests",
                            "overdueDataRequests", "note");
                    assertThat(((Number) b.get("unpaidSettlements")).longValue()).isGreaterThanOrEqualTo(1);
                    @SuppressWarnings("unchecked")
                    Map<String, Object> d = (Map<String, Object>) b.get("deliveries");
                    assertThat(d).containsKeys("created", "delivered", "failed", "cancelled", "failureRatePercent", "punctualityPercent");
                });

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        web.get().uri("/api/v1/admin/exports/settlements.csv?from=" + today.minusDays(1) + "&to=" + today.plusDays(1))
                .headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk()
                .expectHeader().valueEquals("X-Has-More", "false")
                .expectHeader().contentTypeCompatibleWith("text/csv")
                .expectBody(String.class).value(csv -> {
                    assertThat(csv).startsWith("id,reference_type,reference_id,payer,payee,amount,currency,method,status,");
                    assertThat(csv).contains(id.toString()).contains("7500").contains("UNPAID");
                });
    }
}
