package com.yowyob.tiibntick.core.linkback.domain.model;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.domain.exception.DaoZoneDomainException;
import com.yowyob.tiibntick.core.linkback.domain.exception.LinkAccessDeniedException;
import com.yowyob.tiibntick.core.linkback.domain.exception.PoolingException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Parcel pooling: where it is worth it, and the steps of a transfer")
class PoolingTest {

    // All on the same meridian: 0.01 degree of latitude is about 1.11 km.
    private static final GeoPoint GIVER = GeoPoint.of(3.90, 11.50);
    private static final GeoPoint PARCEL_DESTINATION = GeoPoint.of(3.80, 11.50);   // 11.1 km from the giver
    private static final GeoPoint HUB = GeoPoint.of(3.85, 11.50);                    // half way
    private static final PoolingPolicy POLICY = PoolingPolicy.defaults(new BigDecimal("100000"));

    // ── the plan ────────────────────────────────────────────────────────

    @Test
    @DisplayName("a taker whose own route passes through the hub and the destination makes no detour: worth it")
    void onTheWay() {
        var plan = PoolingPlanner.evaluate(POLICY, GIVER, PARCEL_DESTINATION, GeoPoint.of(3.86, 11.50), GeoPoint.of(3.78, 11.50), HUB);
        assertThat(plan).isPresent();
        assertThat(plan.get().giverToHubKm()).isBetween(5.4, 5.7);
        assertThat(plan.get().hubToDestinationKm()).isBetween(5.4, 5.7);
        assertThat(plan.get().giverSavedKm()).isBetween(5.4, 5.7);
        assertThat(plan.get().takerDetourKm()).isLessThan(0.05);
        assertThat(plan.get().netSavedKm()).isGreaterThan(5.0);
        assertThat(plan.get().allowedDetourKm()).isLessThanOrEqualTo(2.0);
    }

    @Test
    @DisplayName("a taker who would have to go far out of their way is not asked: detour over the limit")
    void tooFarOffRoute() {
        assertThat(PoolingPlanner.evaluate(POLICY, GIVER, PARCEL_DESTINATION, GeoPoint.of(3.85, 11.60), GeoPoint.of(3.85, 11.70), HUB)).isEmpty();
    }

    @Test
    @DisplayName("the detour is capped by 2 km and by 15 % of the taker's own route, whichever is smaller")
    void detourCaps() {
        GeoPoint taker = GeoPoint.of(3.86, 11.514);
        GeoPoint takerEnd = GeoPoint.of(3.78, 11.514);
        assertThat(PoolingPlanner.evaluate(POLICY, GIVER, PARCEL_DESTINATION, taker, takerEnd, HUB)).isPresent();
        var strictPercent = new PoolingPolicy(2.0, 0.5, Duration.ofMinutes(30), 1.0, BigDecimal.TEN);
        assertThat(PoolingPlanner.evaluate(strictPercent, GIVER, PARCEL_DESTINATION, taker, takerEnd, HUB)).isEmpty();
        var strictKm = new PoolingPolicy(0.01, 15.0, Duration.ofMinutes(30), 1.0, BigDecimal.TEN);
        assertThat(PoolingPlanner.evaluate(strictKm, GIVER, PARCEL_DESTINATION, taker, takerEnd, HUB)).isEmpty();
    }

    @Test
    @DisplayName("a hub that saves the giver less than a kilometre (as far away as the destination) is not worth a transfer")
    void givingMustSaveSomething() {
        GeoPoint asFarAsTheDestination = GeoPoint.of(4.00, 11.50); // 11.1 km from the giver, on the other side
        assertThat(PoolingPlanner.evaluate(POLICY, GIVER, PARCEL_DESTINATION, asFarAsTheDestination, GeoPoint.of(3.78, 11.50), asFarAsTheDestination)).isEmpty();
        var demanding = new PoolingPolicy(2.0, 15.0, Duration.ofMinutes(30), 20.0, BigDecimal.TEN);
        assertThat(PoolingPlanner.evaluate(demanding, GIVER, PARCEL_DESTINATION, GeoPoint.of(3.86, 11.50), GeoPoint.of(3.78, 11.50), HUB)).isEmpty();
        // dropping the parcel just before the end saves the giver only 0.55 km; right after the start, nearly everything
        GeoPoint nearDestination = GeoPoint.of(3.805, 11.50);
        assertThat(PoolingPlanner.evaluate(POLICY, GIVER, PARCEL_DESTINATION, GeoPoint.of(3.806, 11.50), GeoPoint.of(3.78, 11.50), nearDestination)).isEmpty();
        GeoPoint nearStart = GeoPoint.of(3.89, 11.50);
        assertThat(PoolingPlanner.evaluate(POLICY, GIVER, PARCEL_DESTINATION, GeoPoint.of(3.891, 11.50), GeoPoint.of(3.78, 11.50), nearStart))
                .hasValueSatisfying(plan -> assertThat(plan.giverSavedKm()).isGreaterThan(9.5));
    }

    @Test
    @DisplayName("values of the zone replace the cautious defaults; high value is by amount")
    void policyFromZoneRules() {
        PoolingPolicy zone = POLICY.with(Map.of(DaoRuleType.POOLING_MAX_DETOUR_KM, 0.5, DaoRuleType.POOLING_VALIDITY_MINUTES, 10.0));
        assertThat(zone.maxDetourKm()).isEqualTo(0.5);
        assertThat(zone.maxDetourPercent()).isEqualTo(15.0);
        assertThat(zone.validity()).isEqualTo(Duration.ofMinutes(10));
        assertThat(POLICY.isHighValue(new BigDecimal("100000"))).isTrue();
        assertThat(POLICY.isHighValue(new BigDecimal("99999"))).isFalse();
        assertThat(POLICY.isHighValue(null)).isFalse();
    }

    @Test
    @DisplayName("pooling parameters are numbers in a sensible range, and never make a job 'broken'")
    void parameterRules() {
        assertThat(DaoRuleType.POOLING_MAX_DETOUR_KM.normalise("1.5")).isEqualTo("1.5");
        assertThat(DaoRuleType.POOLING_VALIDITY_MINUTES.normalise("45.0")).isEqualTo("45");
        assertThatThrownBy(() -> DaoRuleType.POOLING_MAX_DETOUR_PERCENT.normalise("150")).isInstanceOf(DaoZoneDomainException.class);
        assertThatThrownBy(() -> DaoRuleType.POOLING_VALIDITY_MINUTES.normalise("2")).isInstanceOf(DaoZoneDomainException.class);
        assertThatThrownBy(() -> DaoRuleType.POOLING_MAX_DETOUR_KM.normalise("far")).isInstanceOf(DaoZoneDomainException.class);
        assertThat(DaoRuleType.POOLING_MAX_DETOUR_KM.isParameter()).isTrue();
        assertThat(DaoRuleType.MAX_WEIGHT_KG.isParameter()).isFalse();
        var rule = new DaoZoneRule(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                DaoRuleType.POOLING_MAX_DETOUR_KM, "1", true, Instant.now());
        assertThat(DaoRuleChecker.check(java.util.List.of(rule), RuleEnforcement.ENFORCE,
                new DaoRuleContext("CAR", 500.0, Instant.now(), java.util.Set.of()), java.time.ZoneId.of("Africa/Douala"))).isEmpty();
    }

    // ── the steps ───────────────────────────────────────────────────────

    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID A = UUID.randomUUID();
    private static final UUID B = UUID.randomUUID();
    private static final UUID HUB_ID = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-12-24T10:00:00Z");

    private static PoolingSuggestion suggestion() {
        var plan = PoolingPlanner.evaluate(POLICY, GIVER, PARCEL_DESTINATION, GeoPoint.of(3.86, 11.50), GeoPoint.of(3.78, 11.50), HUB).get();
        return PoolingSuggestion.suggest(TENANT, UUID.randomUUID(), A, B, UUID.randomUUID(), HUB_ID, "Relais Bastos", HUB, plan, POLICY, NOW);
    }

    @Test
    @DisplayName("a suggestion starts waiting for both, valid for 30 minutes, the giver responsible")
    void start() {
        PoolingSuggestion s = suggestion();
        assertThat(s.getStatus()).isEqualTo(PoolingStatus.SUGGESTED);
        assertThat(s.getExpiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(30)));
        assertThat(s.getResponsibleId()).isEqualTo(A);
        assertThat(s.involves(A)).isTrue();
        assertThat(s.involves(UUID.randomUUID())).isFalse();
    }

    @Test
    @DisplayName("it needs both accords; one refusal ends it; strangers cannot answer; nobody answers after the deadline")
    void answers() {
        PoolingSuggestion s = suggestion();
        s.answerBy(A, true, NOW.plusSeconds(60));
        assertThat(s.getStatus()).isEqualTo(PoolingStatus.SUGGESTED);
        assertThatThrownBy(() -> s.answerBy(UUID.randomUUID(), true, NOW)).isInstanceOf(LinkAccessDeniedException.class);
        s.answerBy(B, true, NOW.plusSeconds(120));
        assertThat(s.getStatus()).isEqualTo(PoolingStatus.ACCEPTED);
        assertThatThrownBy(() -> s.answerBy(A, false, NOW.plusSeconds(130))).isInstanceOf(PoolingException.class);

        PoolingSuggestion refused = suggestion();
        refused.answerBy(B, false, NOW.plusSeconds(10));
        assertThat(refused.getStatus()).isEqualTo(PoolingStatus.DECLINED);

        PoolingSuggestion late = suggestion();
        assertThatThrownBy(() -> late.answerBy(A, true, NOW.plus(Duration.ofMinutes(31)))).hasMessageContaining("expired");
        late.expire(NOW.plus(Duration.ofMinutes(31)));
        assertThat(late.getStatus()).isEqualTo(PoolingStatus.EXPIRED);
    }

    @Test
    @DisplayName("the giver stays responsible until the taker confirms reception; steps cannot be skipped or taken by the wrong person")
    void transfer() {
        PoolingSuggestion s = suggestion();
        assertThatThrownBy(() -> s.markDeposited(A, NOW)).isInstanceOf(PoolingException.class);
        s.answerBy(A, true, NOW);
        s.answerBy(B, true, NOW);
        assertThatThrownBy(() -> s.markDeposited(B, NOW)).isInstanceOf(LinkAccessDeniedException.class);
        assertThatThrownBy(() -> s.complete(B, NOW)).isInstanceOf(PoolingException.class);

        s.markDeposited(A, NOW.plusSeconds(600));
        assertThat(s.getStatus()).isEqualTo(PoolingStatus.DEPOSITED);
        assertThat(s.getResponsibleId()).isEqualTo(A);
        assertThatThrownBy(() -> s.complete(A, NOW)).isInstanceOf(LinkAccessDeniedException.class);
        assertThatThrownBy(() -> s.cancelBy(A, NOW)).hasMessageContaining("too late");

        s.complete(B, NOW.plusSeconds(1200));
        assertThat(s.getStatus()).isEqualTo(PoolingStatus.COMPLETED);
        assertThat(s.getResponsibleId()).isEqualTo(B);
        assertThat(s.getCompletedAt()).isEqualTo(NOW.plusSeconds(1200));
    }

    @Test
    @DisplayName("either courier may withdraw before the deposit, nobody else")
    void cancel() {
        PoolingSuggestion s = suggestion();
        assertThatThrownBy(() -> s.cancelBy(UUID.randomUUID(), NOW)).isInstanceOf(LinkAccessDeniedException.class);
        s.cancelBy(B, NOW);
        assertThat(s.getStatus()).isEqualTo(PoolingStatus.CANCELLED);
        assertThat(s.getStatus().isLive()).isFalse();
        assertThatThrownBy(() -> s.cancelBy(A, NOW)).isInstanceOf(PoolingException.class);
    }

    @Test
    @DisplayName("a courier cannot hand a parcel over to themselves")
    void notToYourself() {
        var plan = PoolingPlanner.evaluate(POLICY, GIVER, PARCEL_DESTINATION, GeoPoint.of(3.86, 11.50), GeoPoint.of(3.78, 11.50), HUB).get();
        assertThatThrownBy(() -> PoolingSuggestion.suggest(TENANT, UUID.randomUUID(), A, A, UUID.randomUUID(), HUB_ID, "x", HUB, plan, POLICY, NOW))
                .isInstanceOf(PoolingException.class);
    }
}
