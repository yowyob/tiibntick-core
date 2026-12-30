package com.yowyob.tiibntick.core.linkback.application.port.out;

import com.yowyob.tiibntick.core.linkback.domain.model.DaoZoneRule;
import com.yowyob.tiibntick.core.linkback.domain.model.RuleEnforcement;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface DaoRuleRepository {

    /** Keeps the rule of an approved proposal; a second save for the same proposal changes nothing. */
    Mono<Void> save(DaoZoneRule rule);

    Flux<DaoZoneRule> findByZone(UUID tenantId, UUID zoneId, boolean activeOnly);

    Mono<RuleEnforcement> enforcementOf(UUID tenantId, UUID zoneId);

    /** False when the zone does not exist in this tenant. */
    Mono<Boolean> setEnforcement(UUID tenantId, UUID zoneId, RuleEnforcement enforcement);

    /** False when there is no such active rule in this tenant. */
    Mono<Boolean> deactivate(UUID tenantId, UUID ruleId);
}
