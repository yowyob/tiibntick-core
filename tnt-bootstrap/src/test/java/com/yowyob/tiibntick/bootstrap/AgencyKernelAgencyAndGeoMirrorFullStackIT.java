package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.common.tenant.PlatformTenant;
import com.yowyob.tiibntick.core.geo.application.port.in.ICheckHubAcceptsDepositsUseCase;
import com.yowyob.tiibntick.core.geo.application.port.in.IFindNearbyHubsUseCase;
import com.yowyob.tiibntick.core.geo.application.port.in.IManageRelayHubUseCase;
import com.yowyob.tiibntick.core.geo.application.port.in.IReserveHubSlotUseCase;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.organization.application.port.out.BranchRepositoryPort;
import com.yowyob.tiibntick.core.organization.application.port.out.HubRepositoryPort;
import com.yowyob.tiibntick.core.organization.domain.model.Branch;
import com.yowyob.tiibntick.core.organization.domain.model.HubRelais;
import com.yowyob.tiibntick.core.organization.domain.vo.OrganizationId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * D-224 on the real application and PostgreSQL (l7): a branch and an agency relay point keep the Kernel AGENCY id
 * apart from the Kernel organization id and are found by it, and the geo-core mirror of an agency relay point is
 * created under the same id, approved, found by the platform's hub search and open to deposits.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named = "TNT_IT_KAFKA_BOOTSTRAP", matches = ".+")
@DisplayName("D-224 — Kernel agency id on branches and agency relay points, geo-core mirror")
class AgencyKernelAgencyAndGeoMirrorFullStackIT {

    private static final UUID TENANT = PlatformTenant.id();
    private static final Duration WAIT = Duration.ofSeconds(20);

    @DynamicPropertySource
    static void infrastructure(DynamicPropertyRegistry registry) {
        registry.add("KAFKA_BOOTSTRAP", () -> System.getenv("TNT_IT_KAFKA_BOOTSTRAP"));
        registry.add("DB_HOST", () -> env("TNT_IT_DB_HOST", "localhost"));
        registry.add("DB_PORT", () -> env("TNT_IT_DB_PORT", "5433"));
        registry.add("DB_NAME", () -> env("TNT_IT_DB_NAME", "tiibntick_core"));
        registry.add("DB_USER", () -> env("TNT_IT_DB_USER", "tiibntick"));
        registry.add("DB_PASSWORD", () -> env("TNT_IT_DB_PASSWORD", "tiibntick_pass"));
        registry.add("REDIS_HOST", () -> env("TNT_IT_REDIS_HOST", "localhost"));
        registry.add("REDIS_PORT", () -> env("TNT_IT_REDIS_PORT", "6379"));
        registry.add("TNT_PLATFORM_TENANT_ID", TENANT::toString);
        registry.add("DB_POOL_MAX_SIZE", () -> "30");
        registry.add("ELASTICSEARCH_ENABLED", () -> "false");
        registry.add("TNT_SENTIMENT_ENABLED", () -> "false");
        registry.add("JWT_AUTO_GENERATE_KEY_PAIR", () -> "true");
        registry.add("TNT_ROLES_PROVISION_ON_STARTUP", () -> "false");
        registry.add("tnt.kernel.base-url", () -> "http://localhost:9");
        registry.add("tnt.kernel.api-key", () -> "it-none");
        registry.add("tnt.kernel.client-id", () -> "it-none");
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    @MockitoBean ReactiveJwtDecoder jwtDecoder;
    @Autowired DatabaseClient db;
    @Autowired BranchRepositoryPort branches;
    @Autowired HubRepositoryPort hubs;
    @Autowired IManageRelayHubUseCase manageRelayHub;
    @Autowired IFindNearbyHubsUseCase findNearby;
    @Autowired IReserveHubSlotUseCase reserve;
    @Autowired ICheckHubAcceptsDepositsUseCase deposits;

    @Test
    @DisplayName("a branch and an agency relay point are saved with, and found by, their Kernel agency id")
    void kernelAgencyIdIsStoredAndResolved() {
        UUID kernelOrg = UUID.randomUUID();
        UUID kernelAgencyBranch = UUID.randomUUID();
        UUID kernelAgencyHub = UUID.randomUUID();
        UUID coreAgency = UUID.randomUUID();
        db.sql("INSERT INTO tnt_agency (id, organization_id, tenant_id, name) VALUES (:id, :org, :t, 'Agence IT D-224')")
                .bind("id", coreAgency).bind("org", kernelOrg).bind("t", TENANT).fetch().rowsUpdated().block(WAIT);

        Branch branch = branches.save(Branch.create(kernelOrg, kernelAgencyBranch, OrganizationId.of(coreAgency),
                TENANT, "Biyem-Assi", "Face carrefour", null)).block(WAIT);
        HubRelais hub = hubs.save(HubRelais.create(kernelOrg, kernelAgencyHub, TENANT, "Hub Tongolo", 30,
                "POINT(9.70 4.05)", null, null)).block(WAIT);

        Branch foundBranch = branches.findByKernelAgencyId(kernelAgencyBranch).block(WAIT);
        assertThat(foundBranch.getId()).isEqualTo(branch.getId());
        assertThat(foundBranch.getKernelAgencyId()).isEqualTo(kernelAgencyBranch);
        assertThat(foundBranch.getOrganizationId()).isEqualTo(kernelOrg);
        HubRelais foundHub = hubs.findByKernelAgencyId(kernelAgencyHub).block(WAIT);
        assertThat(foundHub.getId()).isEqualTo(hub.getId());
        assertThat(foundHub.getKernelAgencyId()).isEqualTo(kernelAgencyHub);
        assertThat(branches.findByKernelAgencyId(UUID.randomUUID()).block(WAIT)).isNull();
    }

    @Test
    @DisplayName("the geo-core mirror: same id, approved, owned by the branch, found nearby, open to deposits, idempotent")
    void geoMirror() {
        UUID hubId = UUID.randomUUID();
        UUID owner = UUID.randomUUID();
        double lat = 2.0 + ThreadLocalRandom.current().nextDouble(0, 2.0);
        double lon = 13.0 + ThreadLocalRandom.current().nextDouble(0, 2.0);
        GeoPoint where = GeoPoint.of(lat, lon);

        var hub = manageRelayHub.registerAgencyHub(hubId, TENANT, owner, where, "Hub IT D-224", "DLA", 5, null)
                .block(WAIT);
        assertThat(hub.id()).isEqualTo(hubId);

        Map<String, Object> row = db.sql("SELECT branch_id, approval_status, capacity_slots, status "
                        + "FROM tnt_geography.relay_hubs WHERE id = :id").bind("id", hubId).fetch().one().block(WAIT);
        assertThat(row.get("branch_id")).isEqualTo(owner);
        assertThat(row.get("approval_status")).isEqualTo("APPROVED");
        assertThat(row.get("capacity_slots")).isEqualTo(5);

        assertThat(findNearby.findNearbyAvailableHubs(where, 2.0, TENANT).collectList().block(WAIT))
                .extracting("id").contains(hubId);
        deposits.requireAcceptsDeposits(hubId).block(WAIT);
        assertThat(reserve.reserveSlot(hubId, TENANT).block(WAIT).currentOccupancy()).isEqualTo(1);

        // idempotent: same id, no second row; a new capacity resizes it
        manageRelayHub.registerAgencyHub(hubId, TENANT, owner, where, "Hub IT D-224", "DLA", 8, null).block(WAIT);
        Map<String, Object> after = db.sql("SELECT count(*) AS n, max(capacity_slots) AS cap "
                        + "FROM tnt_geography.relay_hubs WHERE id = :id").bind("id", hubId).fetch().one().block(WAIT);
        assertThat(((Number) after.get("n")).intValue()).isEqualTo(1);
        assertThat(((Number) after.get("cap")).intValue()).isEqualTo(8);
    }
}
