package com.yowyob.tiibntick.core.linkback.adapter.out.persistence;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.adapter.out.persistence.repository.NetworkAlertR2dbcRepository;
import com.yowyob.tiibntick.core.linkback.adapter.out.persistence.repository.NetworkNodeR2dbcRepository;
import com.yowyob.tiibntick.core.linkback.domain.model.AlertSeverity;
import com.yowyob.tiibntick.core.linkback.domain.model.AlertType;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardListing;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardListingKind;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkAlert;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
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

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * What a held person (suspended or banned) loses in Link, against a real PostgreSQL + PostGIS with the module's own
 * migration files (D-320): their board entries and alerts are skipped by every read, the rankings leave them out, and
 * lifting the hold gives it all back (nothing was deleted).
 */
@Testcontainers
@Tag("integration")
class LinkStandingHoldPersistenceIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:16-3.4").asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("tnt_link_hold").withUsername("tnt_test").withPassword("tnt_test_secret");

    private static final UUID TENANT = UUID.randomUUID();
    private static StandingHoldPersistenceAdapter holds;
    private static BoardListingPersistenceAdapter board;
    private static NetworkAlertPersistenceAdapter alertAdapter;
    private static NetworkNodePersistenceAdapter nodeAdapter;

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
        for (String file : List.of("001-create-tnt-link-schema", "002-create-network-alerts", "003-create-network-nodes", "004-create-dao-zones",
                "005-create-leaderboard-index", "006-extend-network-nodes", "007-add-spatial-gist-indexes", "008-network-nodes-projection",
                "009-link-privacy-moderation-expiry", "010-link-dao-rules-and-read-receipts", "011-link-board-listings", "013-link-reputation-challenges-geofence",
                "015-link-node-kernel-context", "016-link-node-hidden-by-standing", "017-link-person-standing-hold")) {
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
        holds = new StandingHoldPersistenceAdapter(db);
        board = new BoardListingPersistenceAdapter(db);
        alertAdapter = new NetworkAlertPersistenceAdapter(ctx.getBean(NetworkAlertR2dbcRepository.class));
        nodeAdapter = new NetworkNodePersistenceAdapter(ctx.getBean(NetworkNodeR2dbcRepository.class));
    }

    @Test
    @DisplayName("hold is true the first time only, the level can change, release says whether there was a hold, heldAmong lists the held")
    void holdLifecycle() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        assertThat(holds.isHeld(a).block()).isFalse();
        assertThat(holds.hold(a, "SUSPENDED").block()).isTrue();
        assertThat(holds.hold(a, "SUSPENDED").block()).isFalse();
        assertThat(holds.hold(a, "BANNED").block()).isFalse();
        assertThat(holds.isHeld(a).block()).isTrue();
        assertThat(holds.heldAmong(List.of(a, b)).collectList().block()).containsExactly(a);
        assertThat(holds.heldAmong(List.of()).collectList().block()).isEmpty();
        assertThat(holds.release(a).block()).isTrue();
        assertThat(holds.release(a).block()).isFalse();
        assertThat(holds.isHeld(a).block()).isFalse();
        assertThat(holds.isHeld(null).block()).isFalse();
    }

    @Test
    @DisplayName("board: a held owner's entries leave nearby and cannot be claimed, then come back untouched when the hold is lifted")
    void boardEntriesAreMasked() {
        Instant now = Instant.now();
        UUID owner = UUID.randomUUID();
        GeoPoint me = GeoPoint.of(3.8600, 11.5000);
        BoardListing mine = board.save(BoardListing.publish(TENANT, owner, BoardListingKind.STORAGE, null, "Held owner's", null,
                BigDecimal.TEN, "XAF", null, GeoPoint.of(3.8610, 11.5000), 5.0, Duration.ofHours(1), 3, now)).block();
        BoardListing other = board.save(BoardListing.publish(TENANT, UUID.randomUUID(), BoardListingKind.STORAGE, null, "Someone else's", null,
                BigDecimal.TEN, "XAF", null, GeoPoint.of(3.8612, 11.5000), 5.0, Duration.ofHours(1), 3, now)).block();

        assertThat(titles(me, now)).contains("Held owner's", "Someone else's");
        holds.hold(owner, "SUSPENDED").block();
        assertThat(titles(me, now)).contains("Someone else's").doesNotContain("Held owner's");
        assertThat(board.claim(TENANT, mine.getId(), UUID.randomUUID(), now).block()).isFalse();
        assertThat(board.findMine(TENANT, owner, 10).collectList().block()).as("the owner still sees their own entry").hasSize(1);

        holds.release(owner).block();
        assertThat(titles(me, now)).contains("Held owner's", "Someone else's");
        assertThat(board.claim(TENANT, mine.getId(), UUID.randomUUID(), now).block()).isTrue();
        assertThat(board.claim(TENANT, other.getId(), UUID.randomUUID(), now).block()).isTrue();
    }

    private static List<String> titles(GeoPoint me, Instant now) {
        return board.findNearby(TENANT, me.latitude(), me.longitude(), List.of(BoardListingKind.STORAGE), now, 50)
                .map(BoardListing::getTitle).collectList().block();
    }

    @Test
    @DisplayName("alerts: a held reporter's active alerts leave the map reads and are listed for the tile events, then come back")
    void alertsAreMasked() {
        UUID reporter = UUID.randomUUID();
        NetworkAlert jam = NetworkAlert.report(TENANT, reporter, AlertType.TRAFFIC_JAM, "d", GeoPoint.of(4.50, 12.50), AlertSeverity.LOW);
        NetworkAlert pothole = NetworkAlert.report(TENANT, UUID.randomUUID(), AlertType.POTHOLE, "d", GeoPoint.of(4.51, 12.51), AlertSeverity.LOW);
        alertAdapter.save(jam).block();
        alertAdapter.save(pothole).block();

        assertThat(alertAdapter.findActiveWithinBoundingBox(TENANT, 4.4, 4.6, 12.4, 12.6).collectList().block()).hasSize(2);
        assertThat(alertAdapter.findActiveByReporter(reporter).map(NetworkAlert::getId).collectList().block()).containsExactly(jam.getId());

        holds.hold(reporter, "BANNED").block();
        assertThat(alertAdapter.findActiveWithinBoundingBox(TENANT, 4.4, 4.6, 12.4, 12.6).map(NetworkAlert::getId).collectList().block())
                .containsExactly(pothole.getId());
        assertThat(alertAdapter.findActiveByTenant(TENANT).map(NetworkAlert::getId).collectList().block()).doesNotContain(jam.getId());
        assertThat(alertAdapter.findById(TENANT, jam.getId()).block()).as("masked, not deleted").isNotNull();
        assertThat(alertAdapter.findActiveByReporter(reporter).collectList().block()).as("still listed, to tell the open maps").hasSize(1);

        holds.release(reporter).block();
        assertThat(alertAdapter.findActiveWithinBoundingBox(TENANT, 4.4, 4.6, 12.4, 12.6).collectList().block()).hasSize(2);
    }

    @Test
    @DisplayName("nodes: findAllByRefId spans tenants, and the leaderboard leaves a node flagged by the standing out")
    void nodesAndLeaderboard() {
        UUID person = UUID.randomUUID();
        UUID tenant = UUID.randomUUID();
        UUID otherTenant = UUID.randomUUID();
        NetworkNode here = NetworkNode.project(tenant, NodeRefType.DELIVERER, person, null, GeoPoint.of(3.85, 11.50), NodeStatus.ONLINE, null);
        here.earnTrust(5);
        NetworkNode there = NetworkNode.project(otherTenant, NodeRefType.DELIVERER, person, null, GeoPoint.of(4.05, 9.70), NodeStatus.ONLINE, null);
        NetworkNode rival = NetworkNode.project(tenant, NodeRefType.DELIVERER, UUID.randomUUID(), null, GeoPoint.of(3.9, 11.6), NodeStatus.ONLINE, null);
        nodeAdapter.save(here).block();
        nodeAdapter.save(there).block();
        nodeAdapter.save(rival).block();

        assertThat(nodeAdapter.findAllByRefId(person).map(NetworkNode::getTenantId).collectList().block()).containsExactlyInAnyOrder(tenant, otherTenant);
        assertThat(nodeAdapter.findTopRanked(tenant, 10).map(NetworkNode::getRefId).collectList().block()).contains(person, rival.getRefId());

        nodeAdapter.setHiddenByStanding(person, true).block();
        assertThat(nodeAdapter.findTopRanked(tenant, 10).map(NetworkNode::getRefId).collectList().block())
                .contains(rival.getRefId()).doesNotContain(person);

        nodeAdapter.setHiddenByStanding(person, false).block();
        assertThat(nodeAdapter.findTopRanked(tenant, 10).map(NetworkNode::getRefId).collectList().block()).contains(person);
    }
}
