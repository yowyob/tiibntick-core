package com.yowyob.tiibntick.core.tp.application.service;

import com.yowyob.tiibntick.core.tp.application.port.in.command.EarnLoyaltyPointsCommand;
import com.yowyob.tiibntick.core.tp.application.port.in.command.RedeemLoyaltyPointsCommand;
import com.yowyob.tiibntick.core.tp.application.port.out.LoyaltyAccountRepository;
import com.yowyob.tiibntick.core.tp.application.port.out.TntTpEventPublisher;
import com.yowyob.tiibntick.core.tp.domain.exception.InsufficientLoyaltyPointsException;
import com.yowyob.tiibntick.core.tp.domain.model.LoyaltyAccount;
import com.yowyob.tiibntick.core.tp.domain.model.enums.LoyaltyTier;
import com.yowyob.tiibntick.core.tp.domain.model.enums.LoyaltyTransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Loyalty service on a repository whose operations are atomic like the SQL ones (conditional debit, increment,
 * insert-if-absent, one movement per account/type/reference). Audit 2026-12-25, IDF-002.
 */
class LoyaltyServiceTest {

    /** In-memory twin of the SQL adapter: every operation is atomic (synchronized), like a single UPDATE. */
    static final class Atomic implements LoyaltyAccountRepository {
        final Map<UUID, int[]> balances = new ConcurrentHashMap<>();   // id -> {available, lifetime, redeemed}
        final Map<UUID, LoyaltyAccount> accounts = new ConcurrentHashMap<>();
        final Map<String, UUID> byThirdParty = new ConcurrentHashMap<>();
        final Map<UUID, LoyaltyTier> tiers = new ConcurrentHashMap<>();
        final Set<String> movements = new HashSet<>();

        private LoyaltyAccount view(UUID id) {
            LoyaltyAccount a = accounts.get(id);
            int[] b = balances.get(id);
            return LoyaltyAccount.reconstitute(id, a.getTenantId(), a.getThirdPartyId(), b[0], b[1], b[2], 0,
                    tiers.get(id), java.util.List.of(), a.getCreatedAt(), Instant.now());
        }

        @Override public Mono<LoyaltyAccount> save(LoyaltyAccount a) { return Mono.just(a); }
        @Override public Mono<LoyaltyAccount> findByThirdPartyId(UUID t, UUID tp) {
            UUID id = byThirdParty.get(t + ":" + tp);
            return id == null ? Mono.empty() : Mono.fromSupplier(() -> view(id));
        }
        @Override public Mono<LoyaltyAccount> findById(UUID id) {
            return accounts.containsKey(id) ? Mono.fromSupplier(() -> view(id)) : Mono.empty();
        }
        @Override public Mono<Boolean> existsByThirdPartyId(UUID t, UUID tp) {
            return Mono.just(byThirdParty.containsKey(t + ":" + tp));
        }
        @Override public synchronized Mono<Boolean> recordTransactionOnce(UUID id, int d, String type, String ref) {
            return Mono.just(movements.add(id + "|" + type + "|" + ref));
        }
        @Override public synchronized Mono<Boolean> insertIfAbsent(LoyaltyAccount a) {
            String key = a.getTenantId() + ":" + a.getThirdPartyId();
            if (byThirdParty.containsKey(key)) {
                return Mono.just(false);
            }
            byThirdParty.put(key, a.getId());
            accounts.put(a.getId(), a);
            balances.put(a.getId(), new int[3]);
            tiers.put(a.getId(), LoyaltyTier.BRONZE);
            return Mono.just(true);
        }
        @Override public synchronized Mono<Boolean> debitIfEnough(UUID id, int p) {
            int[] b = balances.get(id);
            if (b[0] < p) {
                return Mono.just(false);
            }
            b[0] -= p;
            b[2] += p;
            return Mono.just(true);
        }
        @Override public synchronized Mono<Boolean> addPoints(UUID id, int p) {
            int[] b = balances.get(id);
            b[0] += p;
            b[1] += p;
            return Mono.just(true);
        }
        @Override public Mono<Boolean> setTier(UUID id, String tier) {
            tiers.put(id, LoyaltyTier.valueOf(tier));
            return Mono.just(true);
        }
    }

    private final UUID TENANT_ID = UUID.randomUUID();
    private final UUID TP_ID = UUID.randomUUID();
    private final String MISSION_ID = "MISSION-001";

    private Atomic repo;
    private LoyaltyService service;

    @BeforeEach
    void setUp() {
        repo = new Atomic();
        TntTpEventPublisher events = mock(TntTpEventPublisher.class);
        when(events.publish(any())).thenReturn(Mono.empty());
        TntClientProfileService profiles = mock(TntClientProfileService.class);
        when(profiles.updateLoyaltyTierOnProfile(any(), any(), anyInt())).thenReturn(Mono.empty());
        service = new LoyaltyService(repo, profiles, events);
    }

    private LoyaltyAccount accountWith(int points) {
        service.creditCompletedDelivery(new EarnLoyaltyPointsCommand(TENANT_ID, TP_ID, points, "seed")).block();
        return repo.findByThirdPartyId(TENANT_ID, TP_ID).block();
    }

    @Test
    @DisplayName("earn credits the points and moves the tier")
    void earnCreditsAndUpdatesTier() {
        StepVerifier.create(service.earn(new EarnLoyaltyPointsCommand(TENANT_ID, TP_ID, 50, MISSION_ID)))
                .assertNext(a -> {
                    assertThat(a.getAvailablePoints()).isEqualTo(50);
                    assertThat(a.getLifetimePoints()).isEqualTo(50);
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("IDF-002: the same delivery credited twice by the manual route credits once")
    void earnIsIdempotentPerMission() {
        var cmd = new EarnLoyaltyPointsCommand(TENANT_ID, TP_ID, 20, MISSION_ID);
        service.earn(cmd).block();
        LoyaltyAccount second = service.earn(cmd).block();
        assertThat(second.getAvailablePoints()).isEqualTo(20);
    }

    @Test
    @DisplayName("IDF-002: the manual route and the Kafka path share the idempotence key")
    void manualAndKafkaDoNotAddUp() {
        service.creditCompletedDelivery(new EarnLoyaltyPointsCommand(TENANT_ID, TP_ID, 10, MISSION_ID)).block();
        LoyaltyAccount after = service.earn(new EarnLoyaltyPointsCommand(TENANT_ID, TP_ID, 10, MISSION_ID)).block();
        assertThat(after.getAvailablePoints()).isEqualTo(10);
    }

    @Test
    @DisplayName("IDF-002: a manual credit is bounded and needs a delivery reference")
    void earnIsBounded() {
        StepVerifier.create(service.earn(new EarnLoyaltyPointsCommand(TENANT_ID, TP_ID, 1_000_000, MISSION_ID)))
                .expectError(IllegalArgumentException.class).verify();
        StepVerifier.create(service.earn(new EarnLoyaltyPointsCommand(TENANT_ID, TP_ID, 10, " ")))
                .expectError(IllegalArgumentException.class).verify();
    }

    @Test
    @DisplayName("redeem with too few points fails and keeps the balance")
    void redeemWithInsufficientPointsFails() {
        accountWith(10);
        StepVerifier.create(service.redeem(new RedeemLoyaltyPointsCommand(TENANT_ID, TP_ID, 100, "INV-001")))
                .expectError(InsufficientLoyaltyPointsException.class).verify();
        assertThat(repo.findByThirdPartyId(TENANT_ID, TP_ID).block().getAvailablePoints()).isEqualTo(10);
    }

    @Test
    @DisplayName("IDF-002: a redeem retried for the same invoice spends the points once")
    void redeemIsIdempotentPerInvoice() {
        accountWith(100);
        var cmd = new RedeemLoyaltyPointsCommand(TENANT_ID, TP_ID, 60, "INV-1");
        service.redeem(cmd).block();
        LoyaltyAccount again = service.redeem(cmd).block();
        assertThat(again.getAvailablePoints()).isEqualTo(40);
    }

    @Test
    @DisplayName("IDF-002: two concurrent redeems of 60 points on a 100-point balance cannot both succeed")
    void concurrentRedeemsCannotDoubleSpend() {
        accountWith(100);
        Mono<LoyaltyAccount> a = service.redeem(new RedeemLoyaltyPointsCommand(TENANT_ID, TP_ID, 60, "INV-A"))
                .subscribeOn(Schedulers.parallel());
        Mono<LoyaltyAccount> b = service.redeem(new RedeemLoyaltyPointsCommand(TENANT_ID, TP_ID, 60, "INV-B"))
                .subscribeOn(Schedulers.parallel());
        var outcomes = Flux.merge(a.map(x -> "ok").onErrorReturn("refused"), b.map(x -> "ok").onErrorReturn("refused"))
                .collectList().block();
        assertThat(outcomes).containsExactlyInAnyOrder("ok", "refused");
        assertThat(repo.findByThirdPartyId(TENANT_ID, TP_ID).block().getAvailablePoints()).isEqualTo(40);
    }

    @Test
    @DisplayName("IDF-002: concurrent first uses create one account; concurrent credits add up")
    void concurrentFirstUseAndCredits() {
        Flux.range(0, 20).flatMap(i -> service.creditCompletedDelivery(
                new EarnLoyaltyPointsCommand(TENANT_ID, TP_ID, 10, "M-" + i)).subscribeOn(Schedulers.parallel()))
                .collectList().block();
        assertThat(repo.accounts).hasSize(1);
        assertThat(repo.findByThirdPartyId(TENANT_ID, TP_ID).block().getAvailablePoints()).isEqualTo(200);
    }

    @Test
    @DisplayName("the tier follows the lifetime points")
    void loyaltyTierProgresses() {
        accountWith(600);
        assertThat(repo.findByThirdPartyId(TENANT_ID, TP_ID).block().getCurrentTier()).isEqualTo(LoyaltyTier.SILVER);
    }

    @Test
    @DisplayName("a read creates no account")
    void aReadCreatesNothing() {
        LoyaltyAccount a = service.getByThirdPartyId(TENANT_ID, TP_ID).block();
        assertThat(a.getAvailablePoints()).isZero();
        assertThat(repo.accounts).isEmpty();
    }

    @Test
    @DisplayName("a completed delivery is credited once, a redelivered message credits nothing")
    void creditCompletedDeliveryIsIdempotentPerMission() {
        var cmd = new EarnLoyaltyPointsCommand(TENANT_ID, TP_ID, 10, MISSION_ID);
        StepVerifier.create(service.creditCompletedDelivery(cmd))
                .expectNextMatches(a -> a.getLifetimePoints() == 10).verifyComplete();
        StepVerifier.create(service.creditCompletedDelivery(cmd)).verifyComplete();
        assertThat(repo.findByThirdPartyId(TENANT_ID, TP_ID).block().getLifetimePoints()).isEqualTo(10);
    }

    @Test
    void creditCompletedDeliveryWithoutMissionIsRefused() {
        StepVerifier.create(service.creditCompletedDelivery(new EarnLoyaltyPointsCommand(TENANT_ID, TP_ID, 10, null)))
                .expectError(IllegalArgumentException.class).verify();
        assertThat(repo.accounts).isEmpty();
    }
}
