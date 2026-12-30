package com.yowyob.tiibntick.core.linkback.adapter.out.persistence;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.domain.model.PoolingPlanner;
import com.yowyob.tiibntick.core.linkback.domain.model.PoolingPolicy;
import com.yowyob.tiibntick.core.linkback.domain.model.PoolingStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.PoolingSuggestion;
import io.r2dbc.postgresql.PostgresqlConnectionConfiguration;
import io.r2dbc.postgresql.PostgresqlConnectionFactory;
import io.r2dbc.spi.ConnectionFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataIntegrityViolationException;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Parcel pooling against a real PostgreSQL, with the module's own migration files. */
@Testcontainers
@Tag("integration")
class LinkC5PoolingPersistenceIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:16-3.4").asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("tnt_link_c5").withUsername("tnt_test").withPassword("tnt_test_secret");

    private static final UUID TENANT = UUID.randomUUID();
    private static final PoolingPolicy POLICY = PoolingPolicy.defaults(new BigDecimal("100000"));
    private static PoolingSuggestionPersistenceAdapter adapter;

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
        adapter = new PoolingSuggestionPersistenceAdapter(db);
    }

    private static PoolingSuggestion suggestion(UUID delivery, UUID giver, UUID taker, UUID hub, Instant now) {
        GeoPoint hubPoint = GeoPoint.of(3.85, 11.50);
        var plan = PoolingPlanner.evaluate(POLICY, GeoPoint.of(3.90, 11.50), GeoPoint.of(3.80, 11.50),
                GeoPoint.of(3.86, 11.50), GeoPoint.of(3.78, 11.50), hubPoint).orElseThrow();
        return PoolingSuggestion.suggest(TENANT, delivery, giver, taker, UUID.randomUUID(), hub, "Relais Bastos", hubPoint, plan, POLICY, now, true);
    }

    @Test
    @DisplayName("a suggestion goes through its whole life in the database and comes back as it was")
    void roundTripThroughTheSteps() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID hub = UUID.randomUUID();
        Instant now = Instant.now();
        PoolingSuggestion s = adapter.save(suggestion(UUID.randomUUID(), a, b, hub, now)).block();

        PoolingSuggestion read = adapter.findById(TENANT, s.getId()).block();
        assertThat(read.getStatus()).isEqualTo(PoolingStatus.SUGGESTED);
        assertThat(read.getHubPoint()).isEqualTo(s.getHubPoint());
        assertThat(read.getHubName()).isEqualTo("Relais Bastos");
        assertThat(read.getNetSavedKm()).isEqualTo(s.getNetSavedKm());
        assertThat(read.isRoadChecked()).isTrue();
        assertThat(read.getGiverAccepted()).isNull();
        assertThat(read.getResponsibleId()).isEqualTo(a);
        assertThat(adapter.findById(UUID.randomUUID(), s.getId()).block()).isNull();

        read.answerBy(a, true, now);
        adapter.save(read).block();
        PoolingSuggestion halfway = adapter.findById(TENANT, s.getId()).block();
        assertThat(halfway.getGiverAccepted()).isTrue();
        assertThat(halfway.getTakerAccepted()).isNull();

        halfway.answerBy(b, true, now);
        halfway.markDeposited(a, now.plusSeconds(60));
        adapter.save(halfway).block();
        assertThat(adapter.findAtHub(TENANT, hub, List.of("ACCEPTED", "DEPOSITED"), 10).collectList().block())
                .extracting(PoolingSuggestion::getStatus).containsExactly(PoolingStatus.DEPOSITED);

        PoolingSuggestion deposited = adapter.findById(TENANT, s.getId()).block();
        assertThat(deposited.getDepositedAt()).isNotNull();
        deposited.complete(b, now.plusSeconds(120));
        adapter.save(deposited).block();
        PoolingSuggestion done = adapter.findById(TENANT, s.getId()).block();
        assertThat(done.getStatus()).isEqualTo(PoolingStatus.COMPLETED);
        assertThat(done.getResponsibleId()).isEqualTo(b);
        assertThat(done.getCompletedAt()).isNotNull();
        assertThat(adapter.findAtHub(TENANT, hub, List.of("ACCEPTED", "DEPOSITED"), 10).collectList().block()).isEmpty();
    }

    @Test
    @DisplayName("the database allows only one live suggestion per parcel, and frees it once that one is over")
    void oneLivePerDelivery() {
        UUID delivery = UUID.randomUUID();
        Instant now = Instant.now();
        PoolingSuggestion first = adapter.save(suggestion(delivery, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), now)).block();
        assertThatThrownBy(() -> adapter.save(suggestion(delivery, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), now)).block())
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(adapter.findLiveDeliveryIds(TENANT, List.of(delivery, UUID.randomUUID())).collectList().block()).containsExactly(delivery);
        assertThat(adapter.findLiveDeliveryIds(TENANT, List.of()).collectList().block()).isEmpty();

        first.cancelBy(first.getGiverId(), now);
        adapter.save(first).block();
        assertThat(adapter.findLiveDeliveryIds(TENANT, List.of(delivery)).collectList().block()).isEmpty();
        assertThat(adapter.save(suggestion(delivery, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), now)).block()).isNotNull();
    }

    @Test
    @DisplayName("my suggestions: either side, newest first; the expiry sweep takes only unanswered ones past their deadline")
    void mineAndExpiry() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        Instant now = Instant.now();
        PoolingSuggestion old = adapter.save(suggestion(UUID.randomUUID(), a, UUID.randomUUID(), UUID.randomUUID(), now.minus(Duration.ofHours(2)))).block();
        PoolingSuggestion recent = adapter.save(suggestion(UUID.randomUUID(), UUID.randomUUID(), a, UUID.randomUUID(), now)).block();
        adapter.save(suggestion(UUID.randomUUID(), b, UUID.randomUUID(), UUID.randomUUID(), now)).block();

        assertThat(adapter.findInvolving(TENANT, a, 10).collectList().block()).extracting(PoolingSuggestion::getId)
                .containsExactly(recent.getId(), old.getId());
        assertThat(adapter.findInvolving(TENANT, a, 1).collectList().block()).hasSize(1);

        List<UUID> due = adapter.findDueForExpiry(now).map(PoolingSuggestion::getId).collectList().block();
        assertThat(due).contains(old.getId()).doesNotContain(recent.getId());
        old.expire(now);
        adapter.save(old).block();
        assertThat(adapter.findDueForExpiry(now).map(PoolingSuggestion::getId).collectList().block()).doesNotContain(old.getId());
        assertThat(adapter.findById(TENANT, old.getId()).block().getStatus()).isEqualTo(PoolingStatus.EXPIRED);
    }
}
