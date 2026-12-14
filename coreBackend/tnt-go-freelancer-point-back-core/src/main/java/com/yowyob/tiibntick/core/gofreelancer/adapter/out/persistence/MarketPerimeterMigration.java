package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.StartupJobLockPort;
import com.yowyob.tiibntick.core.gofreelancer.application.service.TenantContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Decision D-208 — brings the Core rows that belong to the Go-Freelancer market into the market tenant, once.
 *
 * <p>Go's own {@code gofp_*} tables carry no tenant; the tenant lives in the shared Core tables Go writes into
 * (actor profiles, delivery persons, announcements, deliveries, escrow mirrors). Before D-208 each of them was
 * written in the tenant of the caller's token, so one market was split across as many tenants as there were logins.
 * Rows are recognised by their owner: a user, client or courier known to the Go mirror.
 *
 * <p>Safe to repeat: every statement only touches rows still outside the market tenant, and skips a row whose move
 * would collide with a row already in the market tenant (that one stays where it is and is reported). Taken once per
 * deployment through {@code gofp_startup_jobs}; a failed statement is logged and does not stop the application.
 */
@Slf4j
@Component
public class MarketPerimeterMigration {

    public static final String JOB = "go-market-perimeter-001";

    private static final String GO_USERS = "SELECT core_user_id FROM gofp_users";
    private static final String GO_CLIENT_IDS = "SELECT core_client_id FROM gofp_clients";
    private static final String GO_FREELANCER_IDS = "SELECT core_freelancer_id FROM gofp_freelancers";

    private final DatabaseClient db;
    private final StartupJobLockPort lock;
    private final boolean enabled;
    private final boolean perimeter;

    public MarketPerimeterMigration(DatabaseClient db, StartupJobLockPort lock,
                                    @Value("${tnt.gofreelancer.market-perimeter.migrate:true}") boolean enabled,
                                    @Value("${tnt.gofreelancer.market-perimeter.enabled:true}") boolean perimeter) {
        this.db = db;
        this.lock = lock;
        this.enabled = enabled;
        this.perimeter = perimeter;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        if (!enabled || !perimeter) {
            return;
        }
        run(TenantContextHolder.marketTenant())
                .doOnError(e -> log.error("MARKET_PERIMETER_MIGRATION failed: {}", e.toString()))
                .onErrorResume(e -> Mono.empty())
                .subscribe();
    }

    /** Runs the migration once; the map gives, for each step, the number of rows moved. */
    public Mono<Map<String, Long>> run(UUID market) {
        return lock.claim(JOB, Duration.ofMinutes(30)).flatMap(taken -> {
            if (!taken) {
                return Mono.<Map<String, Long>>empty();
            }
            Map<String, Long> moved = new LinkedHashMap<>();
            return Flux.fromIterable(steps())
                    .concatMap(step -> db.sql(step.sql()).bind("m", market).fetch().rowsUpdated()
                            .doOnNext(n -> moved.put(step.name(), n))
                            .onErrorResume(e -> {
                                log.warn("MARKET_PERIMETER_MIGRATION step {} skipped: {}", step.name(), e.toString());
                                moved.put(step.name(), -1L);
                                return Mono.empty();
                            }))
                    .then(Mono.defer(() -> {
                        log.info("MARKET_PERIMETER_MIGRATION done: {}", moved);
                        return lock.complete(JOB, moved.toString()).thenReturn(moved);
                    }));
        });
    }

    record Step(String name, String sql) {
    }

    static List<Step> steps() {
        return List.of(
                new Step("client_profiles", """
                        UPDATE tnt_actor.client_profiles c SET tenant_id = :m
                        WHERE c.tenant_id <> :m AND (c.actor_id IN (%s) OR c.id IN (%s))
                          AND NOT EXISTS (SELECT 1 FROM tnt_actor.client_profiles x
                                          WHERE x.tenant_id = :m AND x.actor_id = c.actor_id)"""
                        .formatted(GO_USERS, GO_CLIENT_IDS)),
                new Step("freelancer_profiles", """
                        UPDATE tnt_actor.freelancer_profiles f SET tenant_id = :m
                        WHERE f.tenant_id <> :m AND (f.actor_id IN (%s) OR f.id IN (%s))
                          AND NOT EXISTS (SELECT 1 FROM tnt_actor.freelancer_profiles x
                                          WHERE x.tenant_id = :m AND x.actor_id = f.actor_id)"""
                        .formatted(GO_USERS, GO_FREELANCER_IDS)),
                new Step("delivery_persons", """
                        UPDATE tnt_delivery_persons p SET tenant_id = :m
                        WHERE p.tenant_id <> :m AND p.actor_id IN (%s)
                          AND NOT EXISTS (SELECT 1 FROM tnt_delivery_persons x
                                          WHERE x.tenant_id = :m AND x.actor_id = p.actor_id)""".formatted(GO_USERS)),
                new Step("announcements", """
                        UPDATE tnt_delivery_announcements a SET tenant_id = :m
                        WHERE a.tenant_id <> :m AND (a.client_id IN (%s) OR a.client_id IN (%s))"""
                        .formatted(GO_USERS, GO_CLIENT_IDS)),
                new Step("deliveries", """
                        UPDATE tnt_deliveries d SET tenant_id = :m
                        WHERE d.tenant_id <> :m
                          AND (d.announcement_id IN (SELECT id FROM tnt_delivery_announcements WHERE tenant_id = :m)
                               OR d.sender_id IN (%s)
                               OR d.delivery_person_id IN (SELECT id FROM tnt_delivery_persons WHERE tenant_id = :m))"""
                        .formatted(GO_USERS)),
                new Step("escrows", """
                        UPDATE billing.wallet_escrows e SET tenant_id = :m
                        WHERE e.tenant_id <> :m
                          AND e.delivery_id IN (SELECT id FROM tnt_deliveries WHERE tenant_id = :m)"""),
                new Step("cash_collections", """
                        UPDATE billing.wallet_cash_collections c SET tenant_id = :m
                        WHERE c.tenant_id <> :m
                          AND c.delivery_id IN (SELECT id FROM tnt_deliveries WHERE tenant_id = :m)"""),
                new Step("payment_intents", """
                        UPDATE billing.wallet_payment_intents i SET tenant_id = :m
                        WHERE i.tenant_id <> :m
                          AND i.delivery_id IN (SELECT id FROM tnt_deliveries WHERE tenant_id = :m)"""));
    }
}
