package com.yowyob.tiibntick.core.linkback.domain.model;

import com.yowyob.tiibntick.core.linkback.domain.exception.DaoZoneDomainException;
import com.yowyob.tiibntick.core.linkback.domain.exception.LinkAccessDeniedException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("DAO typed rules and votes")
class DaoRulesTest {

    private static final ZoneId DOUALA = ZoneId.of("Africa/Douala"); // UTC+1, no daylight saving
    private static final UUID ZONE = UUID.randomUUID();
    private static final UUID TENANT = UUID.randomUUID();

    private static DaoZoneRule rule(DaoRuleType type, String value) {
        return new DaoZoneRule(UUID.randomUUID(), TENANT, ZONE, UUID.randomUUID(), type, type.normalise(value), true, Instant.now());
    }

    private static Instant at(String utc) {
        return Instant.parse("2026-12-24T" + utc + ":00Z");
    }

    @Test
    @DisplayName("a rule value is put in its normal form, or refused when it does not fit the type")
    void valuesAreChecked() {
        assertThat(DaoRuleType.ALLOWED_VEHICLE_TYPES.normalise(" motorcycle, bicycle ,MOTORCYCLE")).isEqualTo("BICYCLE,MOTORCYCLE");
        assertThat(DaoRuleType.MAX_WEIGHT_KG.normalise("25.0")).isEqualTo("25");
        assertThat(DaoRuleType.MAX_WEIGHT_KG.normalise("2.5")).isEqualTo("2.5");
        assertThat(DaoRuleType.ALLOWED_HOURS.normalise("6:00-20:00".replace("6:", "06:"))).isEqualTo("06:00-20:00");
        assertThat(DaoRuleType.REQUIRED_CERTIFICATION.normalise("food_handling")).isEqualTo("FOOD_HANDLING");
        for (String[] bad : new String[][] {
                {"MAX_WEIGHT_KG", "-3"}, {"MAX_WEIGHT_KG", "heavy"}, {"MAX_WEIGHT_KG", "99999"},
                {"ALLOWED_HOURS", "20:00"}, {"ALLOWED_HOURS", "08:00-08:00"}, {"ALLOWED_HOURS", "late-early"},
                {"ALLOWED_VEHICLE_TYPES", " , "}, {"ALLOWED_VEHICLE_TYPES", "car;bike"},
                {"REQUIRED_CERTIFICATION", "a b"}, {"MAX_WEIGHT_KG", " "}}) {
            assertThatThrownBy(() -> DaoRuleType.valueOf(bad[0]).normalise(bad[1])).as(bad[0] + " " + bad[1])
                    .isInstanceOf(DaoZoneDomainException.class);
        }
    }

    @Test
    @DisplayName("vehicle and weight rules are applied only to what is said about the job")
    void vehicleAndWeight() {
        var rules = List.of(rule(DaoRuleType.ALLOWED_VEHICLE_TYPES, "MOTORCYCLE,BICYCLE"), rule(DaoRuleType.MAX_WEIGHT_KG, "25"));
        assertThat(DaoRuleChecker.check(rules, RuleEnforcement.WARN, new DaoRuleContext("car", 30.0, null, null), DOUALA))
                .extracting(DaoRuleViolation::type).containsExactlyInAnyOrder(DaoRuleType.ALLOWED_VEHICLE_TYPES, DaoRuleType.MAX_WEIGHT_KG);
        assertThat(DaoRuleChecker.check(rules, RuleEnforcement.WARN, new DaoRuleContext("MOTORCYCLE", 25.0, null, null), DOUALA)).isEmpty();
        assertThat(DaoRuleChecker.check(rules, RuleEnforcement.WARN, new DaoRuleContext(null, null, null, null), DOUALA)).isEmpty();
    }

    @Test
    @DisplayName("hours are read in the zone's time, include the start, exclude the end, and may cross midnight")
    void hours() {
        var day = List.of(rule(DaoRuleType.ALLOWED_HOURS, "06:00-20:00"));
        // 05:30 UTC = 06:30 in Douala: inside. 19:30 UTC = 20:30 in Douala: outside.
        assertThat(DaoRuleChecker.check(day, RuleEnforcement.WARN, new DaoRuleContext(null, null, at("05:30"), null), DOUALA)).isEmpty();
        assertThat(DaoRuleChecker.check(day, RuleEnforcement.WARN, new DaoRuleContext(null, null, at("19:30"), null), DOUALA)).hasSize(1);
        assertThat(DaoRuleChecker.check(day, RuleEnforcement.WARN, new DaoRuleContext(null, null, at("05:00"), null), DOUALA)).isEmpty();
        assertThat(DaoRuleChecker.check(day, RuleEnforcement.WARN, new DaoRuleContext(null, null, at("19:00"), null), DOUALA)).hasSize(1);
        var night = List.of(rule(DaoRuleType.ALLOWED_HOURS, "22:00-05:00"));
        assertThat(DaoRuleChecker.check(night, RuleEnforcement.WARN, new DaoRuleContext(null, null, at("22:30"), null), DOUALA)).isEmpty(); // 23:30 local
        assertThat(DaoRuleChecker.check(night, RuleEnforcement.WARN, new DaoRuleContext(null, null, at("02:00"), null), DOUALA)).isEmpty(); // 03:00 local
        assertThat(DaoRuleChecker.check(night, RuleEnforcement.WARN, new DaoRuleContext(null, null, at("12:00"), null), DOUALA)).hasSize(1);
    }

    @Test
    @DisplayName("a certification is demanded only once the carrier is known")
    void certification() {
        var rules = List.of(rule(DaoRuleType.REQUIRED_CERTIFICATION, "FOOD_HANDLING"));
        assertThat(DaoRuleChecker.check(rules, RuleEnforcement.WARN, new DaoRuleContext(null, null, null, null), DOUALA)).isEmpty();
        assertThat(DaoRuleChecker.check(rules, RuleEnforcement.WARN, new DaoRuleContext(null, null, null, Set.of()), DOUALA)).hasSize(1);
        assertThat(DaoRuleChecker.check(rules, RuleEnforcement.WARN, new DaoRuleContext(null, null, null, Set.of("food_handling")), DOUALA)).isEmpty();
    }

    @Test
    @DisplayName("warning mode never blocks; enforcing mode does; a lifted rule is ignored")
    void enforcement() {
        var rules = List.of(rule(DaoRuleType.MAX_WEIGHT_KG, "10"));
        var heavy = new DaoRuleContext(null, 50.0, null, null);
        assertThat(DaoRuleChecker.firstBlocking(DaoRuleChecker.check(rules, RuleEnforcement.WARN, heavy, DOUALA))).isEmpty();
        assertThat(DaoRuleChecker.firstBlocking(DaoRuleChecker.check(rules, RuleEnforcement.ENFORCE, heavy, DOUALA))).isPresent();
        var lifted = List.of(new DaoZoneRule(UUID.randomUUID(), TENANT, ZONE, UUID.randomUUID(), DaoRuleType.MAX_WEIGHT_KG, "10", false, Instant.now()));
        assertThat(DaoRuleChecker.check(lifted, RuleEnforcement.ENFORCE, heavy, DOUALA)).isEmpty();
    }

    private static DaoProposal proposal(DaoRuleType type, String value) {
        return DaoProposal.propose(ZONE, TENANT, "Rule", "d", UUID.randomUUID(), Instant.now().plus(Duration.ofDays(1)), type, value);
    }

    @Test
    @DisplayName("a proposal carries both parts of a rule or none, and keeps the normal form")
    void proposalRule() {
        assertThat(proposal(null, null).hasRule()).isFalse();
        assertThat(proposal(DaoRuleType.MAX_WEIGHT_KG, "12.0").getRuleValue()).isEqualTo("12");
        assertThatThrownBy(() -> proposal(DaoRuleType.MAX_WEIGHT_KG, null)).isInstanceOf(DaoZoneDomainException.class);
        assertThatThrownBy(() -> proposal(null, "12")).isInstanceOf(DaoZoneDomainException.class);
        assertThatThrownBy(() -> proposal(DaoRuleType.MAX_WEIGHT_KG, "lots")).isInstanceOf(DaoZoneDomainException.class);
    }

    @Test
    @DisplayName("before its deadline only an administrator may close a vote; after it anybody may, once")
    void closing() {
        DaoProposal p = proposal(null, null);
        Instant early = Instant.now();
        Instant late = Instant.now().plus(Duration.ofDays(2));
        assertThatThrownBy(() -> p.closeBy(false, early)).isInstanceOf(LinkAccessDeniedException.class);
        assertThat(p.getStatus()).isEqualTo(DaoProposalStatus.OPEN);
        assertThat(p.isDue(early)).isFalse();
        assertThat(p.isDue(late)).isTrue();
        p.closeBy(false, late);
        assertThat(p.getStatus()).isEqualTo(DaoProposalStatus.REJECTED); // no vote for it
        assertThatThrownBy(() -> p.closeBy(true, late)).isInstanceOf(DaoZoneDomainException.class);

        DaoProposal q = proposal(null, null);
        q.vote(true);
        q.closeBy(true, early);
        assertThat(q.getStatus()).isEqualTo(DaoProposalStatus.APPROVED);
    }
}
