package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.ManageDaoRulesUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryDaoZonesUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.DaoRuleRepository;
import com.yowyob.tiibntick.core.linkback.domain.exception.DaoRuleViolationException;
import com.yowyob.tiibntick.core.linkback.domain.exception.DaoZoneDomainException;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleChecker;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleContext;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleViolation;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoZone;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoZoneRule;
import com.yowyob.tiibntick.core.linkback.domain.model.RuleEnforcement;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
public class DaoRuleApplicationService implements ManageDaoRulesUseCase {

    private final DaoRuleRepository rules;
    private final QueryDaoZonesUseCase zones;
    private final ZoneId zoneTime;

    public DaoRuleApplicationService(DaoRuleRepository rules, QueryDaoZonesUseCase zones,
                                     @Value("${tnt.link-back.dao.time-zone:Africa/Douala}") String timeZone) {
        this.rules = rules;
        this.zones = zones;
        this.zoneTime = ZoneId.of(timeZone);
    }

    @Override
    public Mono<List<DaoRuleViolation>> check(UUID tenantId, GeoPoint point, DaoRuleContext context) {
        return zones.findContaining(tenantId, point)
                .concatMap(zone -> violationsIn(tenantId, zone, context))
                .collectList();
    }

    private Flux<DaoRuleViolation> violationsIn(UUID tenantId, DaoZone zone, DaoRuleContext context) {
        return Mono.zip(rules.findByZone(tenantId, zone.getId(), true).collectList(),
                        rules.enforcementOf(tenantId, zone.getId()))
                .flatMapMany(pair -> Flux.fromIterable(
                        DaoRuleChecker.check(pair.getT1(), pair.getT2(), context, zoneTime)));
    }

    @Override
    public Mono<List<DaoRuleViolation>> enforce(UUID tenantId, GeoPoint point, DaoRuleContext context) {
        return check(tenantId, point, context).flatMap(violations ->
                DaoRuleChecker.firstBlocking(violations).isPresent()
                        ? Mono.error(new DaoRuleViolationException(violations))
                        : Mono.just(violations));
    }

    @Override
    public Mono<java.util.Map<com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleType, Double>> parametersAt(UUID tenantId, GeoPoint point) {
        return zones.findContaining(tenantId, point)
                .concatMap(zone -> rules.findByZone(tenantId, zone.getId(), true))
                .filter(rule -> rule.type().isParameter())
                .collect(() -> new java.util.EnumMap<com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleType, Double>(
                                com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleType.class),
                        (map, rule) -> map.merge(rule.type(), Double.parseDouble(rule.value()), Math::min))
                .map(m -> (java.util.Map<com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleType, Double>) m);
    }

    @Override
    public Flux<DaoZoneRule> rulesOf(UUID tenantId, UUID zoneId, boolean activeOnly) {
        return rules.findByZone(tenantId, zoneId, activeOnly);
    }

    @Override
    public Mono<RuleEnforcement> setEnforcement(UUID tenantId, UUID zoneId, RuleEnforcement enforcement) {
        return rules.setEnforcement(tenantId, zoneId, enforcement)
                .flatMap(found -> found ? Mono.just(enforcement)
                        : Mono.error(new DaoZoneDomainException("DAO zone not found: " + zoneId)));
    }

    @Override
    public Mono<Void> lift(UUID tenantId, UUID ruleId) {
        return rules.deactivate(tenantId, ruleId)
                .flatMap(done -> done ? Mono.<Void>empty()
                        : Mono.error(new DaoZoneDomainException("No active rule: " + ruleId)));
    }
}
