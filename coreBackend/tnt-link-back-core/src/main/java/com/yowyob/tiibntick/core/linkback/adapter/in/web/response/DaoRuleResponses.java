package com.yowyob.tiibntick.core.linkback.adapter.in.web.response;

import com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleViolation;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoZoneRule;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class DaoRuleResponses {

    private DaoRuleResponses() {
    }

    public record Rule(UUID id, UUID zoneId, UUID proposalId, String type, String value, boolean active, Instant createdAt) {
        public static Rule of(DaoZoneRule r) {
            return new Rule(r.id(), r.zoneId(), r.proposalId(), r.type().name(), r.value(), r.active(), r.createdAt());
        }
    }

    public record Violation(UUID ruleId, UUID zoneId, String type, String value, boolean blocking) {
        public static Violation of(DaoRuleViolation v) {
            return new Violation(v.ruleId(), v.zoneId(), v.type().name(), v.value(), v.blocking());
        }
    }

    /** {@code allowed} is false when at least one rule is blocking; warnings leave it true. */
    public record Verdict(boolean allowed, List<Violation> violations) {
        public static Verdict of(List<DaoRuleViolation> violations) {
            return new Verdict(violations.stream().noneMatch(DaoRuleViolation::blocking),
                    violations.stream().map(Violation::of).toList());
        }
    }

    public record Enforcement(UUID zoneId, String enforcement) {
    }
}
