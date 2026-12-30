package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.core.tp.application.port.out.LoyaltyAccountRepository;
import com.yowyob.tiibntick.core.tp.domain.model.LoyaltyAccount;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import reactor.core.publisher.Flux;
import reactor.core.scheduler.Schedulers;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** IDF-002 on the real SQL: the conditional debit, the atomic credit and the first-use upsert hold under concurrency. */
@DisplayName("Fidélité — opérations atomiques sur PostgreSQL")
class LoyaltySqlFullStackIT extends RolesFullStackITBase {

    @Autowired LoyaltyAccountRepository loyalty;

    @Test
    @DisplayName("ten concurrent debits of 30 points on a balance of 100: exactly three succeed, never a negative balance")
    void concurrentDebitsCannotOverspend() {
        UUID tp = UUID.randomUUID();
        loyalty.insertIfAbsent(LoyaltyAccount.create(TENANT, tp)).block(WAIT);
        UUID account = loyalty.findByThirdPartyId(TENANT, tp).block(WAIT).getId();
        loyalty.addPoints(account, 100).block(WAIT);

        List<Boolean> results = Flux.range(0, 10)
                .flatMap(i -> loyalty.debitIfEnough(account, 30).subscribeOn(Schedulers.parallel()), 10)
                .collectList().block(WAIT);

        assertThat(results.stream().filter(Boolean::booleanValue).count()).isEqualTo(3);
        LoyaltyAccount after = loyalty.findById(account).block(WAIT);
        assertThat(after.getAvailablePoints()).isEqualTo(10);
        assertThat(after.getRedeemedPoints()).isEqualTo(90);
    }

    @Test
    @DisplayName("concurrent first uses create one account; concurrent credits add up")
    void upsertAndCreditsAreAtomic() {
        UUID tp = UUID.randomUUID();
        Flux.range(0, 8).flatMap(i -> loyalty.insertIfAbsent(LoyaltyAccount.create(TENANT, tp))
                .subscribeOn(Schedulers.parallel()), 8).collectList().block(WAIT);
        Long accounts = db.sql("SELECT count(*) AS n FROM tnt_loyalty_accounts WHERE tenant_id = :t AND third_party_id = :p")
                .bind("t", TENANT).bind("p", tp).map(r -> r.get("n", Long.class)).one().block(WAIT);
        assertThat(accounts).isEqualTo(1);

        UUID account = loyalty.findByThirdPartyId(TENANT, tp).block(WAIT).getId();
        Flux.range(0, 20).flatMap(i -> loyalty.addPoints(account, 5).subscribeOn(Schedulers.parallel()), 10)
                .collectList().block(WAIT);
        assertThat(loyalty.findById(account).block(WAIT).getLifetimePoints()).isEqualTo(100);

        assertThat(loyalty.recordTransactionOnce(account, 10, "EARNED_FROM_DELIVERY", "m-1").block(WAIT)).isTrue();
        assertThat(loyalty.recordTransactionOnce(account, 10, "EARNED_FROM_DELIVERY", "m-1").block(WAIT)).isFalse();
    }
}
