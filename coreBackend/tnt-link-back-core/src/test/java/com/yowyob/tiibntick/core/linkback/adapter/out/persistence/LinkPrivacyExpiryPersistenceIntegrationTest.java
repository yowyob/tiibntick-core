package com.yowyob.tiibntick.core.linkback.adapter.out.persistence;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.adapter.out.persistence.repository.NetworkAlertR2dbcRepository;
import com.yowyob.tiibntick.core.linkback.adapter.out.persistence.repository.NetworkNodeR2dbcRepository;
import com.yowyob.tiibntick.core.linkback.domain.model.AlertSeverity;
import com.yowyob.tiibntick.core.linkback.domain.model.AlertStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.AlertType;
import com.yowyob.tiibntick.core.linkback.domain.model.LocationSharing;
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
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The Link network projection against a real PostgreSQL + PostGIS, with the module's own
 * migration files (not a hand-written table): what the code writes is what the schema accepts.
 */
@Testcontainers
@Tag("integration")
class LinkPrivacyExpiryPersistenceIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:16-3.4").asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("tnt_link_c2").withUsername("tnt_test").withPassword("tnt_test_secret");

    private static final UUID TENANT = UUID.randomUUID();
    private static NetworkNodePersistenceAdapter adapter;
    private static NetworkAlertPersistenceAdapter alertAdapter;
    private static DatabaseClient db;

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
        db = DatabaseClient.create(cf);
        for (String file : List.of("001-create-tnt-link-schema", "002-create-network-alerts", "003-create-network-nodes", "004-create-dao-zones", "005-create-leaderboard-index", "006-extend-network-nodes",
                "007-add-spatial-gist-indexes", "008-network-nodes-projection", "009-link-privacy-moderation-expiry", "013-link-reputation-challenges-geofence", "015-link-node-kernel-context", "016-link-node-hidden-by-standing", "017-link-person-standing-hold")) {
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
        adapter = new NetworkNodePersistenceAdapter(ctx.getBean(NetworkNodeR2dbcRepository.class));
        alertAdapter = new NetworkAlertPersistenceAdapter(ctx.getBean(NetworkAlertR2dbcRepository.class));
    }
    @Test
    @DisplayName("a node's sharing choice and moderation flag survive a round trip, and a second update works")
    void sharingAndModerationRoundTrip() {
        UUID actor = UUID.randomUUID();
        NetworkNode node = NetworkNode.project(TENANT, NodeRefType.DELIVERER, actor, null, GeoPoint.of(3.85, 11.50),
                NodeStatus.ONLINE, null);
        adapter.save(node).block();
        assertThat(adapter.findByRefId(TENANT, actor).block().getLocationSharing()).isEqualTo(LocationSharing.OFF);

        NetworkNode stored = adapter.findByRefId(TENANT, actor).block();
        stored.shareLocation(LocationSharing.EXACT);
        adapter.save(stored).block();
        NetworkNode again = adapter.findByRefId(TENANT, actor).block();
        again.hideByAdmin(true);
        adapter.save(again).block();

        NetworkNode last = adapter.findByRefId(TENANT, actor).block();
        assertThat(last.getLocationSharing()).isEqualTo(LocationSharing.EXACT);
        assertThat(last.isHiddenByAdmin()).isTrue();
    }

    @Test
    @DisplayName("LA-3: a suspended or banned person's nodes (every tenant) carry the standing flag, apart from the moderation flag; lifting clears only its own flag")
    void standingFlagIsSeparateFromModeration() {
        UUID person = UUID.randomUUID();
        UUID otherTenant = UUID.randomUUID();
        NetworkNode here = NetworkNode.project(TENANT, NodeRefType.DELIVERER, person, null, GeoPoint.of(3.85, 11.50), NodeStatus.ONLINE, null);
        NetworkNode there = NetworkNode.project(otherTenant, NodeRefType.DELIVERER, person, null, GeoPoint.of(4.05, 9.70), NodeStatus.ONLINE, null);
        UUID stranger = UUID.randomUUID();
        NetworkNode unrelated = NetworkNode.project(TENANT, NodeRefType.DELIVERER, stranger, null, GeoPoint.of(3.9, 11.6), NodeStatus.ONLINE, null);
        adapter.save(here).block();
        adapter.save(there).block();
        adapter.save(unrelated).block();
        NetworkNode moderated = adapter.findByRefId(TENANT, person).block();
        moderated.hideByAdmin(true);
        adapter.save(moderated).block();

        assertThat(adapter.setHiddenByStanding(person, true).block()).isEqualTo(2L);
        assertThat(adapter.setHiddenByStanding(person, true).block()).as("a replay changes nothing").isEqualTo(0L);
        assertThat(adapter.findByRefId(TENANT, person).block().isHiddenByStanding()).isTrue();
        assertThat(adapter.findByRefId(otherTenant, person).block().isHiddenByStanding()).isTrue();
        assertThat(adapter.findByRefId(TENANT, stranger).block().isHiddenByStanding()).isFalse();

        assertThat(adapter.setHiddenByStanding(person, false).block()).isEqualTo(2L);
        NetworkNode lifted = adapter.findByRefId(TENANT, person).block();
        assertThat(lifted.isHiddenByStanding()).isFalse();
        assertThat(lifted.isHiddenByAdmin()).as("the moderation of an administrator is untouched by a lifting").isTrue();
    }

    @Test
    @DisplayName("LA-3: a position update that read the node before the sanction cannot write the old flag back")
    void staleWriteCannotUndoASanction() {
        UUID person = UUID.randomUUID();
        adapter.save(NetworkNode.project(TENANT, NodeRefType.DELIVERER, person, null, GeoPoint.of(3.85, 11.50), NodeStatus.ONLINE, null)).block();
        NetworkNode stale = adapter.findByRefId(TENANT, person).block();
        assertThat(stale.isHiddenByStanding()).isFalse();

        adapter.setHiddenByStanding(person, true).block();
        stale.markSeen(GeoPoint.of(3.86, 11.51), Instant.now());
        adapter.save(stale).block();

        NetworkNode after = adapter.findByRefId(TENANT, person).block();
        assertThat(after.isHiddenByStanding()).as("the sanction survives the stale save").isTrue();
        assertThat(after.getLastKnownLocation()).as("the position was saved").isEqualTo(GeoPoint.of(3.86, 11.51));
    }

    @Test
    @DisplayName("a confirmation is recorded once per person, in the real table")
    void confirmationIsUniquePerPerson() {
        NetworkAlert alert = NetworkAlert.report(TENANT, UUID.randomUUID(), AlertType.POTHOLE, "d", GeoPoint.of(3.8, 11.5), AlertSeverity.LOW);
        alertAdapter.save(alert).block();
        UUID neighbour = UUID.randomUUID();
        assertThat(alertAdapter.addConfirmation(TENANT, alert.getId(), neighbour).block()).isTrue();
        assertThat(alertAdapter.addConfirmation(TENANT, alert.getId(), neighbour).block()).isFalse();
        assertThat(alertAdapter.addConfirmation(TENANT, alert.getId(), UUID.randomUUID()).block()).isTrue();
    }

    @Test
    @DisplayName("an alert can be updated several times (confirm, confirm, close): the version is carried over")
    void alertSurvivesSeveralUpdates() {
        UUID reporter = UUID.randomUUID();
        NetworkAlert alert = NetworkAlert.report(TENANT, reporter, AlertType.OTHER, "d", GeoPoint.of(3.8, 11.5), AlertSeverity.LOW);
        alertAdapter.save(alert).block();
        for (int i = 0; i < 2; i++) {
            NetworkAlert a = alertAdapter.findById(TENANT, alert.getId()).block();
            a.confirmBy(UUID.randomUUID(), Instant.now());
            alertAdapter.save(a).block();
        }
        NetworkAlert closing = alertAdapter.findById(TENANT, alert.getId()).block();
        closing.resolveBy(reporter);
        alertAdapter.save(closing).block();
        NetworkAlert last = alertAdapter.findById(TENANT, alert.getId()).block();
        assertThat(last.getConfirmCount()).isEqualTo(2);
        assertThat(last.getStatus()).isEqualTo(AlertStatus.RESOLVED);
        assertThat(last.getExpiresAt()).isNotNull();
    }

    @Test
    @DisplayName("an expired alert leaves the nearby query at once, and the sweep finds it as due")
    void expiredAlertsAreNotShown() {
        NetworkAlert jam = NetworkAlert.report(TENANT, UUID.randomUUID(), AlertType.TRAFFIC_JAM, "d", GeoPoint.of(4.50, 12.50), AlertSeverity.LOW);
        alertAdapter.save(jam).block();
        StepVerifier.create(alertAdapter.findActiveWithinBoundingBox(TENANT, 4.4, 4.6, 12.4, 12.6)).expectNextCount(1).verifyComplete();

        db.sql("UPDATE tnt_link.network_alerts SET expires_at = now() - interval '1 minute' WHERE id = :id")
                .bind("id", jam.getId()).then().block();
        StepVerifier.create(alertAdapter.findActiveWithinBoundingBox(TENANT, 4.4, 4.6, 12.4, 12.6)).verifyComplete();
        StepVerifier.create(alertAdapter.findActiveDueForExpiry(Instant.now()).filter(a -> a.getId().equals(jam.getId())))
                .expectNextCount(1).verifyComplete();

        NetworkAlert due = alertAdapter.findById(TENANT, jam.getId()).block();
        due.expire();
        alertAdapter.save(due).block();
        StepVerifier.create(alertAdapter.findActiveDueForExpiry(Instant.now()).filter(a -> a.getId().equals(jam.getId())))
                .verifyComplete();
    }

    @Test
    @DisplayName("the sweep switches off beacons whose time is over and only those")
    void expiredBeaconsAreSwitchedOff() {
        UUID expiredOwner = UUID.randomUUID();
        UUID liveOwner = UUID.randomUUID();
        NetworkNode expired = NetworkNode.register(TENANT, NodeRefType.FREELANCER, expiredOwner, null, null, null, null);
        NetworkNode live = NetworkNode.register(TENANT, NodeRefType.FREELANCER, liveOwner, null, null, null, null);
        expired.activateBeacon("old", 1.0, java.time.Duration.ofMinutes(5));
        live.activateBeacon("new", 1.0, java.time.Duration.ofHours(1));
        adapter.save(expired).block();
        adapter.save(live).block();
        db.sql("UPDATE tnt_link.network_nodes SET beacon_expires_at = now() - interval '1 minute' WHERE ref_id = :r")
                .bind("r", expiredOwner).then().block();

        assertThat(adapter.deactivateExpiredBeacons(Instant.now()).block()).isGreaterThanOrEqualTo(1);
        NetworkNode off = adapter.findByRefId(TENANT, expiredOwner).block();
        assertThat(off.isBeaconActive()).isFalse();
        assertThat(off.getBeaconMessage()).isNull();
        assertThat(adapter.findByRefId(TENANT, liveOwner).block().isBeaconActive()).isTrue();
    }

    @Test
    @DisplayName("search finds by name, city or description, ignoring case, honours the kinds, and takes % and _ literally")
    void searchByText() {
        UUID tenant = UUID.randomUUID();
        NetworkNode relay = NetworkNode.project(tenant, NodeRefType.RELAY_POINT, UUID.randomUUID(), "Relais Bastos Express",
                GeoPoint.of(3.88, 11.52), NodeStatus.ONLINE, 10);
        NetworkNode hub = NetworkNode.project(tenant, NodeRefType.AGENCY_HUB, UUID.randomUUID(), "Hub Mvog-Ada",
                GeoPoint.of(3.84, 11.51), NodeStatus.ONLINE, 10);
        NetworkNode promo = NetworkNode.project(tenant, NodeRefType.RELAY_POINT, UUID.randomUUID(), "Promo 100% Colis",
                GeoPoint.of(3.85, 11.50), NodeStatus.ONLINE, 10);
        NetworkNode other = NetworkNode.project(UUID.randomUUID(), NodeRefType.RELAY_POINT, UUID.randomUUID(), "Relais Bastos Autre Locataire",
                GeoPoint.of(3.88, 11.52), NodeStatus.ONLINE, 10);
        for (NetworkNode n : List.of(relay, hub, promo, other)) {
            adapter.save(n).block();
        }
        var all = List.of("RELAY_POINT", "AGENCY_HUB");
        StepVerifier.create(adapter.searchByText(tenant, "%bastos%", all, 10).map(NetworkNode::getDisplayName))
                .expectNext("Relais Bastos Express").verifyComplete();
        StepVerifier.create(adapter.searchByText(tenant, "%mvog%", all, 10).map(NetworkNode::getDisplayName))
                .expectNext("Hub Mvog-Ada").verifyComplete();
        StepVerifier.create(adapter.searchByText(tenant, "%mvog%", List.of("RELAY_POINT"), 10)).verifyComplete();
        // a literal percent sign matches the promo only; unescaped it would match every name
        StepVerifier.create(adapter.searchByText(tenant, "%100\\%%", all, 10).map(NetworkNode::getDisplayName))
                .expectNext("Promo 100% Colis").verifyComplete();
        StepVerifier.create(adapter.searchByText(tenant, "%\\_%", all, 10)).verifyComplete();
        StepVerifier.create(adapter.searchByText(tenant, "%relais%", all, 1).count()).expectNext(1L).verifyComplete();
    }
}
