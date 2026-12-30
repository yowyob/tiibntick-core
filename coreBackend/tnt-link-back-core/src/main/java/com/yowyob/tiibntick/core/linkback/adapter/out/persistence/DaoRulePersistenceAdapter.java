package com.yowyob.tiibntick.core.linkback.adapter.out.persistence;

import com.yowyob.tiibntick.core.linkback.application.port.out.DaoRuleRepository;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleType;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoZoneRule;
import com.yowyob.tiibntick.core.linkback.domain.model.RuleEnforcement;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DaoRulePersistenceAdapter implements DaoRuleRepository {

    private final DatabaseClient db;

    @Override
    public Mono<Void> save(DaoZoneRule r) {
        return db.sql("INSERT INTO tnt_link.dao_zone_rules (id, tenant_id, zone_id, proposal_id, rule_type, rule_value, active, created_at) "
                        + "VALUES (:id, :tenant, :zone, :proposal, :type, :value, :active, :createdAt) ON CONFLICT (proposal_id) DO NOTHING")
                .bind("id", r.id()).bind("tenant", r.tenantId()).bind("zone", r.zoneId()).bind("proposal", r.proposalId())
                .bind("type", r.type().name()).bind("value", r.value()).bind("active", r.active())
                .bind("createdAt", r.createdAt()).then();
    }

    @Override
    public Flux<DaoZoneRule> findByZone(UUID tenantId, UUID zoneId, boolean activeOnly) {
        return db.sql("SELECT id, tenant_id, zone_id, proposal_id, rule_type, rule_value, active, created_at "
                        + "FROM tnt_link.dao_zone_rules WHERE tenant_id = :tenant AND zone_id = :zone "
                        + (activeOnly ? "AND active " : "") + "ORDER BY created_at")
                .bind("tenant", tenantId).bind("zone", zoneId)
                .map((row, meta) -> new DaoZoneRule(row.get("id", UUID.class), row.get("tenant_id", UUID.class),
                        row.get("zone_id", UUID.class), row.get("proposal_id", UUID.class),
                        DaoRuleType.valueOf(row.get("rule_type", String.class)), row.get("rule_value", String.class),
                        Boolean.TRUE.equals(row.get("active", Boolean.class)), row.get("created_at", Instant.class)))
                .all();
    }

    @Override
    public Mono<RuleEnforcement> enforcementOf(UUID tenantId, UUID zoneId) {
        return db.sql("SELECT rule_enforcement FROM tnt_link.dao_zones WHERE tenant_id = :tenant AND id = :zone")
                .bind("tenant", tenantId).bind("zone", zoneId)
                .map((row, meta) -> RuleEnforcement.valueOf(row.get("rule_enforcement", String.class)))
                .one().defaultIfEmpty(RuleEnforcement.WARN);
    }

    @Override
    public Mono<Boolean> setEnforcement(UUID tenantId, UUID zoneId, RuleEnforcement enforcement) {
        return db.sql("UPDATE tnt_link.dao_zones SET rule_enforcement = :mode, updated_at = :now WHERE tenant_id = :tenant AND id = :zone")
                .bind("mode", enforcement.name()).bind("now", Instant.now()).bind("tenant", tenantId).bind("zone", zoneId)
                .fetch().rowsUpdated().map(n -> n > 0);
    }

    @Override
    public Mono<Boolean> deactivate(UUID tenantId, UUID ruleId) {
        return db.sql("UPDATE tnt_link.dao_zone_rules SET active = FALSE WHERE tenant_id = :tenant AND id = :id AND active")
                .bind("tenant", tenantId).bind("id", ruleId).fetch().rowsUpdated().map(n -> n > 0);
    }
}
