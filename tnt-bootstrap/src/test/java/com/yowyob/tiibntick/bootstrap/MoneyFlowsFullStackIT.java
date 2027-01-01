package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.core.billing.wallet.application.service.CashClosureService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Wave 4 money flows on the assembled application (D-361, D-367, D-369, D-373): adjustable rules, cash closure with
 * variance, overdue alert, unpaid board, statements with CSV, daily check, cash on delivery guards. The Kernel is not
 * reachable here: what needs it (the recovery of a debt, a remittance) is checked as "recorded, recovery to retry".
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Money flows of wave 4 on the assembled application")
class MoneyFlowsFullStackIT extends RolesFullStackITBase {

    @Autowired CashClosureService closures;

    /** A token of an ordinary app user holding what a courier or a sender holds for these routes. */
    private static String appUser(UUID user) {
        String value = "it-" + UUID.randomUUID();
        TOKENS.put(value, org.springframework.security.oauth2.jwt.Jwt.withTokenValue(value).header("alg", "none")
                .subject(user.toString()).issuedAt(java.time.Instant.now()).expiresAt(java.time.Instant.now().plusSeconds(900))
                .claim("tid", TENANT.toString())
                .claim("permissions", List.of("wallet:read", "payment:process", "announcement:create")).build());
        return value;
    }

    private long count(String sql, String name, Object value) {
        return ((Number) db.sql(sql).bind(name, value).fetch().one().block(WAIT).get("n")).longValue();
    }

    private void insertCash(UUID courier, UUID delivery, String toRemit, String ageHours) {
        db.sql("INSERT INTO billing.wallet_cash_collections (id, tenant_id, delivery_id, kernel_collection_id, "
                        + "courier_actor_id, courier_wallet_id, expected_amount, collected_amount, amount_to_remit, "
                        + "currency, status, created_at, updated_at) VALUES (:id, :t, :d, :k, :c, :w, :a, :a, :a, 'XAF', "
                        + "'COLLECTED', NOW() - (:age || ' hours')::interval, NOW() - (:age || ' hours')::interval)")
                .bind("id", UUID.randomUUID()).bind("t", TENANT).bind("d", delivery).bind("k", UUID.randomUUID())
                .bind("c", courier).bind("w", UUID.randomUUID()).bind("a", new java.math.BigDecimal(toRemit))
                .bind("age", ageHours).fetch().rowsUpdated().block(WAIT);
    }

    @Test
    @Order(1)
    @DisplayName("money rules: defaults, staff only, validated, journaled")
    void moneyRules() {
        String admin = token(ADMIN);
        String user = token(UUID.randomUUID());
        web.get().uri("/api/v1/admin/money-rules").exchange().expectStatus().isUnauthorized();
        web.get().uri("/api/v1/admin/money-rules").headers(h -> h.setBearerAuth(user)).exchange().expectStatus().isForbidden();
        web.get().uri("/api/v1/admin/money-rules").headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk()
                .expectBody(MAP).value(b -> {
                    assertThat(new java.math.BigDecimal(b.get("cashVarianceThreshold").toString())).isEqualByComparingTo("500");
                    assertThat(b.get("cashRemitDeadlineHours")).isEqualTo(48);
                    assertThat(new java.math.BigDecimal(b.get("agencySharePercent").toString())).isEqualByComparingTo("10");
                    assertThat(new java.math.BigDecimal(b.get("codMaxAmount").toString())).isEqualByComparingTo("200000");
                    assertThat(new java.math.BigDecimal(b.get("cancellationFeePercent").toString())).isEqualByComparingTo("20");
                    assertThat(b.get("unpaidReminderDays")).isEqualTo(7);
                });
        Map<String, Object> body = new java.util.HashMap<>(Map.of("cashVarianceThreshold", 500, "cashRemitDeadlineHours", 48,
                "agencySharePercent", 10, "codMaxAmount", 200000, "cancellationFeePercent", 20, "unpaidReminderDays", 7));
        // reason mandatory, values bounded
        web.put().uri("/api/v1/admin/money-rules").headers(h -> h.setBearerAuth(admin)).bodyValue(body).exchange()
                .expectStatus().isBadRequest();
        body.put("reason", "test");
        body.put("agencySharePercent", 150);
        web.put().uri("/api/v1/admin/money-rules").headers(h -> h.setBearerAuth(admin)).bodyValue(body).exchange()
                .expectStatus().isBadRequest();
        web.put().uri("/api/v1/admin/money-rules").headers(h -> h.setBearerAuth(user)).bodyValue(body).exchange()
                .expectStatus().isForbidden();
        body.put("agencySharePercent", 12);
        body.put("reason", "raise the agency share");
        web.put().uri("/api/v1/admin/money-rules").headers(h -> h.setBearerAuth(admin)).bodyValue(body).exchange()
                .expectStatus().isOk().expectBody(MAP)
                .value(b -> assertThat(new java.math.BigDecimal(b.get("agencySharePercent").toString())).isEqualByComparingTo("12"));
        assertThat(count("SELECT count(*) AS n FROM administration.tnt_admin_actions WHERE action = :a",
                "a", "PLATFORM_MONEY_RULES_CHANGED")).isGreaterThanOrEqualTo(1L);
        // back to the default
        body.put("agencySharePercent", 10);
        body.put("reason", "restore");
        web.put().uri("/api/v1/admin/money-rules").headers(h -> h.setBearerAuth(admin)).bodyValue(body).exchange()
                .expectStatus().isOk();
    }

    private long count(String sql, String name, String value) {
        return ((Number) db.sql(sql).bind(name, value).fetch().one().block(WAIT).get("n")).longValue();
    }

    @Test
    @Order(2)
    @DisplayName("cash closure: a gap within the threshold is noted, a shortage beyond it opens a case and a debt")
    void cashClosure() {
        String admin = token(ADMIN);
        UUID noted = UUID.randomUUID();
        insertCash(noted, UUID.randomUUID(), "6000", "1");
        insertCash(noted, UUID.randomUUID(), "4000", "1");
        String courier = appUser(noted);
        web.get().uri("/api/v1/billing/cash-closures/mine/expected").headers(h -> h.setBearerAuth(courier)).exchange()
                .expectStatus().isOk().expectBody(MAP).value(b -> {
                    assertThat(new java.math.BigDecimal(b.get("expected").toString())).isEqualByComparingTo("10000");
                    assertThat(b.get("lines")).isEqualTo(2);
                });
        web.post().uri("/api/v1/billing/cash-closures").headers(h -> h.setBearerAuth(courier))
                .bodyValue(Map.of("remittedAmount", 9700)).exchange().expectStatus().isOk().expectBody(MAP).value(b -> {
                    assertThat(b.get("kind")).isEqualTo("NOTED");
                    assertThat(b.get("status")).isEqualTo("NOTED");
                    assertThat(new java.math.BigDecimal(b.get("variance").toString())).isEqualByComparingTo("300");
                });
        // closed once: nothing left to close
        web.post().uri("/api/v1/billing/cash-closures").headers(h -> h.setBearerAuth(courier))
                .bodyValue(Map.of("remittedAmount", 0)).exchange().expectStatus().isEqualTo(409);

        UUID shortCourier = UUID.randomUUID();
        insertCash(shortCourier, UUID.randomUUID(), "10000", "1");
        String[] closureId = new String[1];
        web.post().uri("/api/v1/billing/cash-closures").headers(h -> h.setBearerAuth(appUser(shortCourier)))
                .bodyValue(Map.of("remittedAmount", 9000, "note", "a bill was lost")).exchange().expectStatus().isOk()
                .expectBody(MAP).value(b -> {
                    assertThat(b.get("kind")).isEqualTo("SHORT");
                    assertThat(b.get("status")).isEqualTo("CASE_OPENED");
                    assertThat(b.get("debtId")).isNotNull();
                    closureId[0] = b.get("id").toString();
                });
        assertThat(count("SELECT count(*) AS n FROM billing.wallet_debts WHERE reference = :r AND reason = 'CASH_VARIANCE'",
                "r", "CASH_CLOSURE:" + closureId[0])).isEqualTo(1L);
        assertThat(count("SELECT count(*) AS n FROM billing.wallet_exceptions WHERE type = 'CASH_VARIANCE' AND reference = :r",
                "r", closureId[0])).isEqualTo(1L);

        // staff view and counting
        web.get().uri("/api/v1/admin/cash-closures?status=CASE_OPENED&size=100").headers(h -> h.setBearerAuth(token(UUID.randomUUID())))
                .exchange().expectStatus().isForbidden();
        web.get().uri("/api/v1/admin/cash-closures?status=CASE_OPENED&size=100").headers(h -> h.setBearerAuth(admin))
                .exchange().expectStatus().isOk().expectBody(LIST).value(l ->
                        assertThat(l.stream().anyMatch(m -> closureId[0].equals(m.get("id").toString()))).isTrue());
        UUID counted = UUID.randomUUID();
        insertCash(counted, UUID.randomUUID(), "3000", "1");
        web.post().uri("/api/v1/admin/cash-closures").headers(h -> h.setBearerAuth(admin))
                .bodyValue(Map.of("courierActorId", counted, "remittedAmount", 3000)).exchange().expectStatus().isOk()
                .expectBody(MAP).value(b -> assertThat(b.get("kind")).isEqualTo("EXACT"));
        assertThat(count("SELECT count(*) AS n FROM administration.tnt_admin_actions WHERE action = :a", "a", "CASH_CLOSURE"))
                .isGreaterThanOrEqualTo(1L);
    }

    @Test
    @Order(3)
    @DisplayName("cash kept past the deadline is raised once to the administrator")
    void overdueCash() {
        UUID courier = UUID.randomUUID();
        UUID delivery = UUID.randomUUID();
        insertCash(courier, delivery, "5000", "60");
        closures.alertOverdue().block(WAIT);
        closures.alertOverdue().block(WAIT);
        assertThat(count("SELECT count(*) AS n FROM billing.wallet_exceptions WHERE type = 'CASH_REMIT_OVERDUE' "
                + "AND delivery_id = :d", "d", delivery)).isEqualTo(1L);
        // a fresh collection is not overdue
        UUID fresh = UUID.randomUUID();
        insertCash(courier, fresh, "1000", "2");
        closures.alertOverdue().block(WAIT);
        assertThat(count("SELECT count(*) AS n FROM billing.wallet_exceptions WHERE type = 'CASH_REMIT_OVERDUE' "
                + "AND delivery_id = :d", "d", fresh)).isZero();
    }

    private UUID insertSettlement(String type, UUID payee, String amount, String status, String ageDays) {
        UUID id = UUID.randomUUID();
        db.sql("INSERT INTO billing.wallet_settlements (id, tenant_id, reference_type, reference_id, payer_user_id, "
                        + "payee_user_id, amount, currency, method, status, commission_rate, commission_amount, "
                        + "commission_status, created_at, updated_at) VALUES (:id, :t, :type, :ref, :payer, :payee, :a, "
                        + "'XAF', 'WALLET_TRANSFER', :s, 0.05, 0, 'NONE', NOW() - (:age || ' days')::interval, NOW())")
                .bind("id", id).bind("t", TENANT).bind("type", type).bind("ref", UUID.randomUUID())
                .bind("payer", UUID.randomUUID()).bind("payee", payee).bind("a", new java.math.BigDecimal(amount))
                .bind("s", status).bind("age", ageDays).fetch().rowsUpdated().block(WAIT);
        return id;
    }

    @Test
    @Order(4)
    @DisplayName("unpaid board, mark paid with a note, reminders after the delay, monthly statement and CSV")
    void boardRemindersAndStatements() {
        String admin = token(ADMIN);
        String user = token(UUID.randomUUID());
        UUID relay = UUID.randomUUID();
        UUID old = insertSettlement("RELAY_DEPOSIT", relay, "1500", "UNPAID", "10");
        UUID recent = insertSettlement("RELAY_DEPOSIT", relay, "800", "UNPAID", "1");
        insertSettlement("RELAY_DEPOSIT", relay, "400", "CASH_COLLECTED", "1");

        web.get().uri("/api/v1/admin/settlements/unpaid").headers(h -> h.setBearerAuth(user)).exchange().expectStatus().isForbidden();
        web.get().uri("/api/v1/admin/settlements/unpaid?type=RELAY_DEPOSIT&size=100").headers(h -> h.setBearerAuth(admin))
                .exchange().expectStatus().isOk().expectBody(LIST).value(l -> {
                    List<String> ids = l.stream().map(m -> m.get("id").toString()).toList();
                    assertThat(ids).contains(old.toString(), recent.toString());
                    assertThat(ids.indexOf(old.toString())).isLessThan(ids.indexOf(recent.toString()));
                });
        web.get().uri("/api/v1/admin/settlements/unpaid?type=RELAY_DEPOSIT&olderThanDays=7&size=100").headers(h -> h.setBearerAuth(admin))
                .exchange().expectStatus().isOk().expectBody(LIST).value(l -> {
                    List<String> ids = l.stream().map(m -> m.get("id").toString()).toList();
                    assertThat(ids).contains(old.toString()).doesNotContain(recent.toString());
                });

        // reminders: only the one unpaid for more than 7 days, once per period
        com.yowyob.tiibntick.core.billing.wallet.application.service.UnpaidSettlementService board = unpaidService;
        board.remind().block(WAIT);
        board.remind().block(WAIT);
        assertThat(count("SELECT reminder_count AS n FROM billing.wallet_settlements WHERE id = :i", "i", old)).isEqualTo(1L);
        assertThat(count("SELECT reminder_count AS n FROM billing.wallet_settlements WHERE id = :i", "i", recent)).isZero();
        assertThat(count("SELECT count(*) AS n FROM billing.wallet_exceptions WHERE type = 'UNPAID_SETTLEMENT' AND reference = :r",
                "r", old + "#1")).isEqualTo(1L);

        // mark paid: staff only, note mandatory, journaled, once
        web.post().uri("/api/v1/admin/settlements/" + old + "/mark-paid?note=x").headers(h -> h.setBearerAuth(user)).exchange()
                .expectStatus().isForbidden();
        web.post().uri("/api/v1/admin/settlements/" + old + "/mark-paid?note=").headers(h -> h.setBearerAuth(admin)).exchange()
                .expectStatus().isBadRequest();
        web.post().uri("/api/v1/admin/settlements/" + old + "/mark-paid?note=bank transfer ref 42").headers(h -> h.setBearerAuth(admin))
                .exchange().expectStatus().isOk().expectBody(MAP).value(b -> assertThat(b.get("status")).isEqualTo("PAID"));
        web.post().uri("/api/v1/admin/settlements/" + old + "/mark-paid?note=again").headers(h -> h.setBearerAuth(admin)).exchange()
                .expectStatus().isEqualTo(409);
        assertThat(count("SELECT count(*) AS n FROM administration.tnt_admin_actions WHERE action = 'SETTLEMENT_MARK_PAID' "
                + "AND object_id = :i", "i", old.toString())).isEqualTo(1L);

        // statement of the relay for the current month, as the relay and as the administrator
        // the month of the "recent" settlement (created one day ago): on the 1st of a month it is the previous month
        String month = java.time.YearMonth.from(java.time.LocalDate.now(java.time.ZoneOffset.UTC).minusDays(1)).toString();
        String relayToken = appUser(relay);
        web.get().uri("/api/v1/billing/statements/mine?month=" + month).headers(h -> h.setBearerAuth(relayToken)).exchange()
                .expectStatus().isOk().expectBody(MAP).value(b -> {
                    assertThat(new java.math.BigDecimal(b.get("totalUnpaid").toString())).isEqualByComparingTo("800");
                    // the 10-day-old settlement belongs to the previous month in the first days of a month
                    assertThat(((List<?>) b.get("lines")).size()).isBetween(2, 3);
                });
        web.get().uri("/api/v1/billing/statements/mine?month=nonsense").headers(h -> h.setBearerAuth(relayToken)).exchange()
                .expectStatus().isBadRequest();
        web.get().uri("/api/v1/billing/statements/mine.csv?month=" + month).headers(h -> h.setBearerAuth(relayToken)).exchange()
                .expectStatus().isOk().expectHeader().contentTypeCompatibleWith("text/csv")
                .expectBody(String.class).value(csv -> assertThat(csv).startsWith("date,type,reference,method,status,amount,commission,currency")
                        .contains("TOTAL_UNPAID,,,,,800"));
        web.get().uri("/api/v1/admin/statements?partyId=" + relay + "&month=" + month).headers(h -> h.setBearerAuth(user)).exchange()
                .expectStatus().isForbidden();
        web.get().uri("/api/v1/admin/statements.csv?partyId=" + relay + "&month=" + month).headers(h -> h.setBearerAuth(admin)).exchange()
                .expectStatus().isOk().expectHeader().contentTypeCompatibleWith("text/csv");
    }

    @Autowired com.yowyob.tiibntick.core.billing.wallet.application.service.UnpaidSettlementService unpaidService;

    private long count(String sql, String name, UUID value) {
        return ((Number) db.sql(sql).bind(name, value).fetch().one().block(WAIT).get("n")).longValue();
    }

    @Test
    @Order(5)
    @DisplayName("daily check: an escrow settlement whose escrow is not released is raised once")
    void reconciliation() {
        String admin = token(ADMIN);
        UUID payee = UUID.randomUUID();
        UUID settlement = insertSettlement("DELIVERY", payee, "2000", "PAID", "1");
        db.sql("UPDATE billing.wallet_settlements SET method = 'ESCROW' WHERE id = :i").bind("i", settlement).fetch()
                .rowsUpdated().block(WAIT);
        web.post().uri("/api/v1/admin/reconciliation/run").headers(h -> h.setBearerAuth(token(UUID.randomUUID()))).exchange()
                .expectStatus().isForbidden();
        web.post().uri("/api/v1/admin/reconciliation/run").headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk()
                .expectBody(MAP).value(b -> assertThat(((Number) b.get("gaps")).intValue()).isGreaterThanOrEqualTo(1));
        web.post().uri("/api/v1/admin/reconciliation/run").headers(h -> h.setBearerAuth(admin)).exchange().expectStatus().isOk();
        assertThat(count("SELECT count(*) AS n FROM billing.wallet_exceptions WHERE type = 'RECONCILIATION_SETTLEMENT' "
                + "AND reference LIKE :r", "r", settlement + ":%")).isEqualTo(1L);
    }

    @Test
    @Order(6)
    @DisplayName("cash on delivery: unknown delivery 404, amount must be positive, nothing announced without a payment")
    void cashOnDeliveryGuards() {
        String sender = appUser(UUID.randomUUID());
        UUID delivery = UUID.randomUUID();
        web.put().uri("/api/v1/billing/deliveries/" + delivery + "/cod").bodyValue(Map.of("amount", 1000)).exchange()
                .expectStatus().isUnauthorized();
        web.put().uri("/api/v1/billing/deliveries/" + delivery + "/cod").headers(h -> h.setBearerAuth(sender))
                .bodyValue(Map.of("amount", 0)).exchange().expectStatus().isBadRequest();
        web.put().uri("/api/v1/billing/deliveries/" + delivery + "/cod").headers(h -> h.setBearerAuth(sender))
                .bodyValue(Map.of("amount", 1000)).exchange().expectStatus().isNotFound();
        web.get().uri("/api/v1/billing/deliveries/" + delivery + "/cod").headers(h -> h.setBearerAuth(sender)).exchange()
                .expectStatus().isNotFound();
    }

}
