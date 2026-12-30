package com.yowyob.tiibntick.core.linkback.domain.model;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Applies a zone's rules to a job. Pure: no I/O, so each rule type is easy to prove. */
public final class DaoRuleChecker {

    private DaoRuleChecker() {
    }

    /** The rules (of one zone) that the job breaks, marked blocking when that zone enforces. */
    public static List<DaoRuleViolation> check(List<DaoZoneRule> rules, RuleEnforcement enforcement,
                                               DaoRuleContext context, ZoneId zoneTime) {
        boolean blocking = enforcement == RuleEnforcement.ENFORCE;
        return rules.stream().filter(DaoZoneRule::active)
                .filter(rule -> broken(rule, context, zoneTime))
                .map(rule -> new DaoRuleViolation(rule.id(), rule.zoneId(), rule.type(), rule.value(), blocking))
                .toList();
    }

    static boolean broken(DaoZoneRule rule, DaoRuleContext ctx, ZoneId zoneTime) {
        return switch (rule.type()) {
            case ALLOWED_VEHICLE_TYPES -> ctx.vehicleType() != null
                    && !Set.copyOf(Arrays.asList(rule.value().split(","))).contains(ctx.vehicleType().toUpperCase());
            case MAX_WEIGHT_KG -> ctx.weightKg() != null && ctx.weightKg() > Double.parseDouble(rule.value());
            case ALLOWED_HOURS -> ctx.at() != null && !withinHours(rule.value(), ctx.at(), zoneTime);
            case REQUIRED_CERTIFICATION -> ctx.certifications() != null
                    && !ctx.certifications().stream().map(String::toUpperCase).collect(Collectors.toSet())
                            .contains(rule.value());
            // Parameters set numbers for pooling; they never make a job "broken".
            case POOLING_MAX_DETOUR_KM, POOLING_MAX_DETOUR_PERCENT, POOLING_VALIDITY_MINUTES -> false;
        };
    }

    /** Whether the instant falls in {@code HH:mm-HH:mm} (start included, end excluded), across midnight too. */
    static boolean withinHours(String range, Instant at, ZoneId zoneTime) {
        String[] parts = range.split("-");
        LocalTime from = LocalTime.parse(parts[0]);
        LocalTime to = LocalTime.parse(parts[1]);
        LocalTime now = at.atZone(zoneTime).toLocalTime();
        return from.isBefore(to) ? !now.isBefore(from) && now.isBefore(to) : !now.isBefore(from) || now.isBefore(to);
    }

    /** First blocking violation, if any. */
    public static Optional<DaoRuleViolation> firstBlocking(List<DaoRuleViolation> violations) {
        return violations.stream().filter(DaoRuleViolation::blocking).findFirst();
    }
}
