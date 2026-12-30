package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleContext;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleViolation;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoZoneRule;
import com.yowyob.tiibntick.core.linkback.domain.model.RuleEnforcement;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/** The rules a zone voted for, and their application to a job: warning first, refusal only where a zone enforces. */
public interface ManageDaoRulesUseCase {

    /** The rules the job breaks in every zone that contains the point; blocking ones are those of enforcing zones. */
    Mono<List<DaoRuleViolation>> check(UUID tenantId, GeoPoint point, DaoRuleContext context);

    /** Like {@link #check}, but fails with {@code DaoRuleViolationException} when a blocking rule is broken. */
    Mono<List<DaoRuleViolation>> enforce(UUID tenantId, GeoPoint point, DaoRuleContext context);

    /** The numbers pooling uses, as voted by the zones around the point; the strictest (smallest) wins when zones overlap. */
    Mono<java.util.Map<com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleType, Double>> parametersAt(UUID tenantId, GeoPoint point);

    Flux<DaoZoneRule> rulesOf(UUID tenantId, UUID zoneId, boolean activeOnly);

    Mono<RuleEnforcement> setEnforcement(UUID tenantId, UUID zoneId, RuleEnforcement enforcement);

    Mono<Void> lift(UUID tenantId, UUID ruleId);
}
