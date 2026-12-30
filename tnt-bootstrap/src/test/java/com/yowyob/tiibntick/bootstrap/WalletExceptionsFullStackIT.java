package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.core.billing.wallet.application.service.WalletExceptionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** MET-006 on the assembled application: the money cases left to the administrator are stored, listed, resolved. */
@DisplayName("Money cases left to the administrator: stored once, listed, resolved with a note and a journal line")
class WalletExceptionsFullStackIT extends RolesFullStackITBase {

    @Autowired WalletExceptionService exceptions;

    @Test
    void storedOnceListedAndResolved() {
        UUID delivery = UUID.randomUUID();
        String ref = delivery.toString();
        exceptions.report(TENANT, "PAYMENT_UNRECORDED", ref, delivery, new BigDecimal("1500"), "XAF", "first").block(WAIT);
        // the same case reported again (a replay) does not duplicate it
        exceptions.report(TENANT, "PAYMENT_UNRECORDED", ref, delivery, new BigDecimal("1500"), "XAF", "again").block(WAIT);
        assertThat(db.sql("SELECT count(*) AS n FROM billing.wallet_exceptions WHERE reference = :r").bind("r", ref)
                .fetch().one().block(WAIT).get("n")).isEqualTo(1L);

        String admin = token(ADMIN);
        String user = token(UUID.randomUUID());
        web.get().uri("/api/v1/admin/wallet-exceptions?status=OPEN").exchange().expectStatus().isUnauthorized();
        web.get().uri("/api/v1/admin/wallet-exceptions?status=OPEN").headers(h -> h.setBearerAuth(user)).exchange()
                .expectStatus().isForbidden();
        UUID[] id = new UUID[1];
        web.get().uri("/api/v1/admin/wallet-exceptions?status=OPEN&size=100").headers(h -> h.setBearerAuth(admin)).exchange()
                .expectStatus().isOk().expectBody(LIST).value(l -> {
                    Map<String, Object> mine = l.stream().filter(m -> ref.equals(m.get("reference"))).findFirst().orElseThrow();
                    assertThat(mine.get("type")).isEqualTo("PAYMENT_UNRECORDED");
                    assertThat(mine.get("status")).isEqualTo("OPEN");
                    id[0] = UUID.fromString(mine.get("id").toString());
                });

        // a note is mandatory; an ordinary account cannot resolve
        web.post().uri("/api/v1/admin/wallet-exceptions/" + id[0] + "/resolve?note=x").headers(h -> h.setBearerAuth(user)).exchange()
                .expectStatus().isForbidden();
        web.post().uri("/api/v1/admin/wallet-exceptions/" + id[0] + "/resolve?note=").headers(h -> h.setBearerAuth(admin))
                .exchange().expectStatus().isBadRequest();
        web.post().uri("/api/v1/admin/wallet-exceptions/" + id[0] + "/resolve?note=paid by hand").headers(h -> h.setBearerAuth(admin))
                .exchange().expectStatus().isOk().expectBody(MAP).value(b -> assertThat(b.get("status")).isEqualTo("RESOLVED"));
        // already resolved: nothing to resolve
        web.post().uri("/api/v1/admin/wallet-exceptions/" + id[0] + "/resolve?note=again").headers(h -> h.setBearerAuth(admin))
                .exchange().expectStatus().isNotFound();
        assertThat(db.sql("SELECT count(*) AS n FROM administration.tnt_admin_actions WHERE action = 'WALLET_EXCEPTION_RESOLVE' "
                + "AND object_id = :i").bind("i", id[0].toString()).fetch().one().block(WAIT).get("n")).isEqualTo(1L);
    }
}
