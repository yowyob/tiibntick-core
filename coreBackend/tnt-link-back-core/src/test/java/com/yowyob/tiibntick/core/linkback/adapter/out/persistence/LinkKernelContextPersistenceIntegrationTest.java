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
import com.yowyob.tiibntick.core.linkback.domain.model.KernelScope;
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
class LinkKernelContextPersistenceIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:16-3.4").asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("tnt_link_d255").withUsername("tnt_test").withPassword("tnt_test_secret");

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
        alertAdapter = new NetworkAlertPersistenceAdapter(ctx.getBean(NetworkAlertR2dbcRepository.class));
    }
    private NetworkNode located(UUID tenant, UUID actor, GeoPoint at, UUID org, UUID agency) {
        NetworkNode node = NetworkNode.project(tenant, NodeRefType.DELIVERER, actor, null, at, NodeStatus.ONLINE, null);
        node.claimKernelContext(org, agency);
        return adapter.save(node).block();
    }

    @Test
    @DisplayName("the Kernel context survives a round trip and a second update")
    void contextRoundTrip() {
        UUID actor = UUID.randomUUID();
        UUID org = UUID.randomUUID();
        UUID agency = UUID.randomUUID();
        located(TENANT, actor, GeoPoint.of(3.85, 11.50), org, null);
        NetworkNode stored = adapter.findByRefId(TENANT, actor).block();
        assertThat(stored.getKernelOrganizationId()).isEqualTo(org);
        assertThat(stored.getKernelAgencyId()).isNull();
        stored.claimKernelContext(org, agency);
        adapter.save(stored).block();
        NetworkNode again = adapter.findByRefId(TENANT, actor).block();
        assertThat(again.getKernelOrganizationId()).isEqualTo(org);
        assertThat(again.getKernelAgencyId()).isEqualTo(agency);
    }

    @Test
    @DisplayName("members are found by organization or by agency, inside the box, in their own tenant only")
    void membersAreFoundByContext() {
        UUID org = UUID.randomUUID();
        UUID otherOrg = UUID.randomUUID();
        UUID agency = UUID.randomUUID();
        UUID colleague = UUID.randomUUID();
        UUID sameOrgOtherAgency = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();
        UUID farAway = UUID.randomUUID();
        UUID otherTenant = UUID.randomUUID();
        located(TENANT, colleague, GeoPoint.of(3.85, 11.50), org, agency);
        located(TENANT, sameOrgOtherAgency, GeoPoint.of(3.86, 11.51), org, UUID.randomUUID());
        located(TENANT, stranger, GeoPoint.of(3.85, 11.52), otherOrg, null);
        located(TENANT, farAway, GeoPoint.of(4.90, 12.50), org, agency);
        located(UUID.randomUUID(), otherTenant, GeoPoint.of(3.85, 11.50), org, agency);
        // a node with no position cannot be matched by the box
        adapter.save(NetworkNode.project(TENANT, NodeRefType.DELIVERER, UUID.randomUUID(), null, null, NodeStatus.ONLINE, null)
                .toBuilder().kernelOrganizationId(org).build()).block();

        List<UUID> byOrg = adapter.findMembersWithinBoundingBox(TENANT, KernelScope.ORGANIZATION, org, 3.7, 11.4, 3.95, 11.6)
                .map(NetworkNode::getRefId).collectList().block();
        assertThat(byOrg).containsExactlyInAnyOrder(colleague, sameOrgOtherAgency);

        List<UUID> byAgency = adapter.findMembersWithinBoundingBox(TENANT, KernelScope.AGENCY, agency, 3.7, 11.4, 3.95, 11.6)
                .map(NetworkNode::getRefId).collectList().block();
        assertThat(byAgency).containsExactly(colleague);

        assertThat(adapter.findMembersWithinBoundingBox(TENANT, KernelScope.AGENCY, UUID.randomUUID(), 3.7, 11.4, 3.95, 11.6)
                .collectList().block()).isEmpty();
    }
}
