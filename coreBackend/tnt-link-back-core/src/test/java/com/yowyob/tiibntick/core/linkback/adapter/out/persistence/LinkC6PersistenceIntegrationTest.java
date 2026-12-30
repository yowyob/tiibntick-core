package com.yowyob.tiibntick.core.linkback.adapter.out.persistence;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.adapter.out.persistence.repository.NetworkNodeR2dbcRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.ReputationRepository.ZoneRank;
import com.yowyob.tiibntick.core.linkback.domain.model.DeliveryReputationEvent;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.ZoneChallenge;
import io.r2dbc.postgresql.PostgresqlConnectionConfiguration;
import io.r2dbc.postgresql.PostgresqlConnectionFactory;
import io.r2dbc.spi.ConnectionFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.data.r2dbc.repository.config.EnableR2dbcRepositories;
import org.springframework.r2dbc.core.DatabaseClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Reputation, challenges, relay-point presence and proximity alerts against a real PostgreSQL with the module's migrations. */
@Testcontainers
@Tag("integration")
class LinkC6PersistenceIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:16-3.4").asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("tnt_link_c6").withUsername("tnt_test").withPassword("tnt_test_secret");

    private static final UUID TENANT = UUID.randomUUID();
    private static ReputationPersistenceAdapter reputation;
    private static ChallengePersistenceAdapter challenges;
    private static HubPresencePersistenceAdapter presence;
    private static ProximityAlertPersistenceAdapter alerts;
    private static NetworkNodePersistenceAdapter nodes;

    @Configuration
    @EnableR2dbcRepositories(basePackageClasses = NetworkNodeR2dbcRepository.class)
    static class Config {
        @Bean R2dbcEntityTemplate r2dbcEntityTemplate(ConnectionFactory cf) { return new R2dbcEntityTemplate(cf); }
    }

    @BeforeAll
    static void setUp() throws Exception {
        ConnectionFactory cf = new PostgresqlConnectionFactory(PostgresqlConnectionConfiguration.builder()
                .host(POSTGRES.getHost()).port(POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT))
                .database(POSTGRES.getDatabaseName()).username(POSTGRES.getUsername()).password(POSTGRES.getPassword())
                .build());
        DatabaseClient db = DatabaseClient.create(cf);
        for (String file : List.of("001-create-tnt-link-schema", "002-create-network-alerts", "003-create-network-nodes",
                "004-create-dao-zones", "005-create-leaderboard-index", "006-extend-network-nodes", "007-add-spatial-gist-indexes",
                "008-network-nodes-projection", "009-link-privacy-moderation-expiry", "010-link-dao-rules-and-read-receipts",
                "011-link-board-listings", "012-link-pooling-suggestions", "013-link-reputation-challenges-geofence", "015-link-node-kernel-context", "016-link-node-hidden-by-standing", "014-link-pooling-road-checked")) {
            String sql = new String(new ClassPathResource("db/changelog/" + file + ".sql").getInputStream().readAllBytes(),
                    StandardCharsets.UTF_8);
            for (String statement : sql.lines().filter(l -> !l.trim().startsWith("--")).reduce("", (a, b) -> a + b + "\n")
                    .split(";\\s*\\n")) {
                if (!statement.isBlank()) {
                    db.sql(statement).then().block();
                }
            }
        }
        AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext();
        ctx.registerBean("connectionFactory", ConnectionFactory.class, () -> cf);
        ctx.register(Config.class);
        ctx.refresh();
        reputation = new ReputationPersistenceAdapter(db);
        challenges = new ChallengePersistenceAdapter(db);
        presence = new HubPresencePersistenceAdapter(db);
        alerts = new ProximityAlertPersistenceAdapter(db);
        nodes = new NetworkNodePersistenceAdapter(ctx.getBean(NetworkNodeR2dbcRepository.class));
    }

    private static DeliveryReputationEvent event(UUID delivery, UUID node, UUID zone, boolean verified, Instant at) {
        return new DeliveryReputationEvent(delivery, TENANT, node, zone, verified, verified ? 40.0 : 9000.0, verified ? 10 : 0, at);
    }

    @Test
    @DisplayName("a delivery is recorded once; the zone ranking counts only verified deliveries inside the window")
    void reputationAndRanking() {
        UUID zone = UUID.randomUUID();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        Instant now = Instant.now();
        UUID first = UUID.randomUUID();
        assertThat(reputation.recordOnce(event(first, a, zone, true, now)).block()).isTrue();
        assertThat(reputation.recordOnce(event(first, a, zone, true, now)).block()).isFalse();
        reputation.recordOnce(event(UUID.randomUUID(), a, zone, true, now)).block();
        reputation.recordOnce(event(UUID.randomUUID(), b, zone, true, now)).block();
        reputation.recordOnce(event(UUID.randomUUID(), b, zone, false, now)).block();                                // not verified
        reputation.recordOnce(event(UUID.randomUUID(), b, zone, true, now.minus(Duration.ofDays(60)))).block();     // too old
        reputation.recordOnce(event(UUID.randomUUID(), b, UUID.randomUUID(), true, now)).block();                    // another zone
        reputation.recordOnce(event(UUID.randomUUID(), b, null, true, now)).block();                                 // no zone

        Instant from = now.minus(Duration.ofDays(30));
        Instant to = now.plusSeconds(10);
        List<ZoneRank> ranking = reputation.zoneRanking(TENANT, zone, from, to, 10).collectList().block();
        assertThat(ranking).extracting(ZoneRank::nodeId).containsExactly(a, b);
        assertThat(ranking).extracting(ZoneRank::verifiedDeliveries).containsExactly(2L, 1L);
        assertThat(reputation.zoneRanking(TENANT, zone, from, to, 1).collectList().block()).hasSize(1);
        assertThat(reputation.countVerified(TENANT, zone, b, from, to).block()).isEqualTo(1L);
        assertThat(reputation.countVerified(TENANT, zone, UUID.randomUUID(), from, to).block()).isZero();
        assertThat(reputation.zoneRanking(UUID.randomUUID(), zone, from, to, 10).collectList().block()).isEmpty();
    }

    @Test
    @DisplayName("a challenge round-trips, is listed while open and running, and is won only once per courier")
    void challengeLifecycle() {
        UUID zone = UUID.randomUUID();
        Instant now = Instant.now();
        ZoneChallenge running = ZoneChallenge.create(TENANT, zone, "Bastos 10", "Ten parcels", 10, 100,
                now.minusSeconds(60), now.plus(Duration.ofDays(7)), UUID.randomUUID(), now);
        ZoneChallenge later = ZoneChallenge.create(TENANT, zone, "Next month", null, 5, 20,
                now.plus(Duration.ofDays(10)), now.plus(Duration.ofDays(20)), UUID.randomUUID(), now);
        challenges.save(running).block();
        challenges.save(later).block();

        ZoneChallenge read = challenges.findById(TENANT, running.getId()).block();
        assertThat(read.getTitle()).isEqualTo("Bastos 10");
        assertThat(read.getDescription()).isEqualTo("Ten parcels");
        assertThat(read.getTarget()).isEqualTo(10);
        assertThat(challenges.findById(UUID.randomUUID(), running.getId()).block()).isNull();
        assertThat(challenges.findOpen(TENANT, zone, now, 10).map(ZoneChallenge::getTitle).collectList().block())
                .containsExactly("Bastos 10", "Next month");
        assertThat(challenges.findActiveInZone(TENANT, zone, now).map(ZoneChallenge::getTitle).collectList().block())
                .containsExactly("Bastos 10");

        UUID courier = UUID.randomUUID();
        assertThat(challenges.markCompleted(running.getId(), courier, 100, now).block()).isTrue();
        assertThat(challenges.markCompleted(running.getId(), courier, 100, now).block()).isFalse();
        assertThat(challenges.completedBy(courier, List.of(running.getId(), later.getId())).collectList().block())
                .containsExactly(running.getId());
        assertThat(challenges.completedBy(courier, List.of()).collectList().block()).isEmpty();

        read.cancel();
        challenges.save(read).block();
        assertThat(challenges.findOpen(TENANT, zone, now, 10).map(ZoneChallenge::getTitle).collectList().block()).containsExactly("Next month");
        assertThat(challenges.findOpen(TENANT, null, now, 10).collectList().block()).extracting(ZoneChallenge::getTitle).contains("Next month");
    }

    @Test
    @DisplayName("relay-point presence: entering twice keeps one row, leaving removes it")
    void presenceTracking() {
        UUID hub = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        presence.enter(TENANT, hub, actor, Instant.now().minusSeconds(60)).block();
        presence.enter(TENANT, hub, actor, Instant.now()).block();
        presence.enter(TENANT, hub, UUID.randomUUID(), Instant.now()).block();
        assertThat(presence.presentAt(TENANT, hub).collectList().block()).hasSize(2);
        assertThat(presence.presentAt(UUID.randomUUID(), hub).collectList().block()).isEmpty();
        presence.leave(hub, actor).block();
        assertThat(presence.presentAt(TENANT, hub).collectList().block()).hasSize(1);
    }

    @Test
    @DisplayName("a proximity alert is recorded once per parcel and distance")
    void proximityOnce() {
        UUID delivery = UUID.randomUUID();
        assertThat(alerts.markSent(delivery, 500, Instant.now()).block()).isTrue();
        assertThat(alerts.markSent(delivery, 500, Instant.now()).block()).isFalse();
        assertThat(alerts.markSent(delivery, 150, Instant.now()).block()).isTrue();
    }

    @Test
    @DisplayName("a courier node keeps its delivered count and its experience badge through the database")
    void nodeKeepsDeliveredCount() {
        NetworkNode node = NetworkNode.project(TENANT, NodeRefType.DELIVERER, UUID.randomUUID(), "Paul",
                GeoPoint.of(3.85, 11.5), NodeStatus.ONLINE, null);
        for (int i = 0; i < 5; i++) {
            node.recordVerifiedDelivery(0.2, 10);
        }
        NetworkNode saved = nodes.save(node).block();
        NetworkNode read = nodes.findById(TENANT, saved.getId()).block();
        assertThat(read.getDeliveredCount()).isEqualTo(5);
        assertThat(read.getBadges()).contains("CONFIRMED");
    }
}
