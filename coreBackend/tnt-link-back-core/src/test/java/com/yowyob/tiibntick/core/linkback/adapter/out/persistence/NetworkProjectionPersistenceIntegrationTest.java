package com.yowyob.tiibntick.core.linkback.adapter.out.persistence;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.adapter.out.persistence.repository.NetworkNodeR2dbcRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.ILinkTileEventPublisher;
import com.yowyob.tiibntick.core.linkback.application.port.out.LinkHubSource;
import com.yowyob.tiibntick.core.linkback.application.service.NetworkNodeProjectionService;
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
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The Link network projection against a real PostgreSQL + PostGIS, with the module's own
 * migration files (not a hand-written table): what the code writes is what the schema accepts.
 */
@Testcontainers
@Tag("integration")
class NetworkProjectionPersistenceIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:16-3.4").asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("tnt_link_proj").withUsername("tnt_test").withPassword("tnt_test_secret");

    private static final UUID TENANT = UUID.randomUUID();
    private static NetworkNodePersistenceAdapter adapter;
    private static NetworkNodeProjectionService service;
    private static final List<LinkHubSource.HubView> HUBS = new java.util.ArrayList<>();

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
        for (String file : List.of("001-create-tnt-link-schema", "002-create-network-alerts", "003-create-network-nodes", "004-create-dao-zones", "005-create-leaderboard-index", "006-extend-network-nodes",
                "007-add-spatial-gist-indexes", "008-network-nodes-projection", "009-link-privacy-moderation-expiry", "013-link-reputation-challenges-geofence", "015-link-node-kernel-context", "016-link-node-hidden-by-standing")) {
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
        ILinkTileEventPublisher tiles = mock(ILinkTileEventPublisher.class);
        when(tiles.publishNodeMoved(any())).thenReturn(Mono.empty());
        LinkHubSource hubs = new LinkHubSource() {
            @Override public Flux<HubView> findActiveHubs(UUID t) { return Flux.fromIterable(HUBS); }
            @Override public Mono<HubView> findHub(UUID t, UUID id) { return Flux.fromIterable(HUBS).filter(h -> h.hubId().equals(id)).next(); }
        };
        service = new NetworkNodeProjectionService(adapter, hubs, tiles, (tenant, hubId, name, center) -> Mono.empty());
    }

    @Test
    @DisplayName("an actor's first position is stored, and the next one moves the same row")
    void actorPositionIsStoredOnce() {
        UUID actor = UUID.randomUUID();
        service.projectActorPosition(TENANT, actor, NodeRefType.DELIVERER, GeoPoint.of(3.85, 11.50), Instant.now()).block();
        service.projectActorPosition(TENANT, actor, NodeRefType.DELIVERER, GeoPoint.of(3.90, 11.60), Instant.now()).block();
        StepVerifier.create(adapter.findByRefId(TENANT, actor))
                .assertNext(node -> {
                    assertThat(node.isProjected()).isTrue();
                    assertThat(node.getStatus()).isEqualTo(NodeStatus.ONLINE);
                    assertThat(node.getLastSeenAt()).isNotNull();
                    assertThat(node.getLastKnownLocation().latitude()).isEqualTo(3.90);
                })
                .verifyComplete();
        StepVerifier.create(adapter.findWithinBoundingBox(TENANT, 3.8, 11.4, 4.0, 11.7).filter(n -> n.getRefId().equals(actor)).count())
                .expectNext(1L).verifyComplete();
    }

    @Test
    @DisplayName("hubs are reconciled into rows with their name and kind, and stay one row each on a second pass")
    void hubsAreReconciledOnce() {
        UUID relay = UUID.randomUUID();
        UUID agency = UUID.randomUUID();
        HUBS.clear();
        HUBS.add(new LinkHubSource.HubView(relay, NodeRefType.RELAY_POINT, "Relais Odza", GeoPoint.of(3.80, 11.55), NodeStatus.ONLINE, 25));
        HUBS.add(new LinkHubSource.HubView(agency, NodeRefType.AGENCY_HUB, "Hub Agence Centre", GeoPoint.of(3.86, 11.52), NodeStatus.BUSY, 60));
        StepVerifier.create(service.reconcileHubs(TENANT)).expectNext(2L).verifyComplete();
        HUBS.set(0, new LinkHubSource.HubView(relay, NodeRefType.RELAY_POINT, "Relais Odza 2", GeoPoint.of(3.80, 11.55), NodeStatus.OFFLINE, 25));
        StepVerifier.create(service.reconcileHubs(TENANT)).expectNext(2L).verifyComplete();

        NetworkNode renamed = adapter.findByRefId(TENANT, relay).block();
        assertThat(renamed.getDisplayName()).isEqualTo("Relais Odza 2");
        assertThat(renamed.getRefType()).isEqualTo(NodeRefType.RELAY_POINT);
        assertThat(renamed.getStatus()).isEqualTo(NodeStatus.OFFLINE);
        NetworkNode busy = adapter.findByRefId(TENANT, agency).block();
        assertThat(busy.getRefType()).isEqualTo(NodeRefType.AGENCY_HUB);
        assertThat(busy.getDeclaredCapacityParcels()).isEqualTo(60);
        assertThat(busy.effectiveStatus(Instant.now())).isEqualTo(NodeStatus.BUSY);
    }

    @Test
    @DisplayName("a suspended actor is stored offline")
    void suspendedActorIsStoredOffline() {
        UUID actor = UUID.randomUUID();
        service.projectActorPosition(TENANT, actor, NodeRefType.FREELANCER, GeoPoint.of(3.70, 11.40), Instant.now()).block();
        service.projectActorOperational(TENANT, actor, false).block();
        assertThat(adapter.findByRefId(TENANT, actor).block().getStatus()).isEqualTo(NodeStatus.OFFLINE);
    }
}
