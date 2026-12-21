package com.yowyob.tiibntick.core.agency.org.application.service;

import com.yowyob.tiibntick.core.agency.org.adapter.out.clients.GeoRelayHubPort;
import com.yowyob.tiibntick.core.agency.org.adapter.out.clients.OrganizationCorePort;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyBranchR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyRegistryR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyRelayHubR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyBranchEntity;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyRegistryEntity;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyRelayHubEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * D-224 — an agency relay point keeps the Kernel agency id it corresponds to, passes it to the Core, and is mirrored in
 * geo-core under its Core id so that the platform finds it; the management stays in Agency.
 */
@DisplayName("D-224 — agency relay point: Kernel agency id and geo-core mirror")
class AgencyRelayHubKernelAgencyTest {

    private final AgencyRelayHubR2dbcRepository hubRepo = mock(AgencyRelayHubR2dbcRepository.class);
    private final AgencyRegistryR2dbcRepository agencyRepo = mock(AgencyRegistryR2dbcRepository.class);
    private final AgencyBranchR2dbcRepository branchRepo = mock(AgencyBranchR2dbcRepository.class);
    private final OrganizationCorePort organizationCore = mock(OrganizationCorePort.class);
    private final GeoRelayHubPort geoHubs = mock(GeoRelayHubPort.class);
    private final KernelAgencyBinding kernelAgencyBinding = mock(KernelAgencyBinding.class);
    private AgencyRelayHubService service;

    private final UUID tenant = UUID.randomUUID();
    private final UUID agencyId = UUID.randomUUID();
    private final UUID kernelOrg = UUID.randomUUID();
    private final UUID kernelAgency = UUID.randomUUID();
    private final UUID coreAgency = UUID.randomUUID();
    private final UUID coreHub = UUID.randomUUID();
    private final UUID branchId = UUID.randomUUID();
    private final UUID coreBranch = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        when(kernelAgencyBinding.require(any(), any())).thenReturn(Mono.empty());
        service = new AgencyRelayHubService(hubRepo, agencyRepo, organizationCore, branchRepo, geoHubs,
                kernelAgencyBinding);
        AgencyRegistryEntity agency = AgencyRegistryEntity.builder()
                .id(agencyId).tenantId(tenant).kernelOrganizationId(kernelOrg).coreAgencyId(coreAgency).build();
        when(agencyRepo.findByIdAndTenantId(agencyId, tenant)).thenReturn(Mono.just(agency));
        when(hubRepo.existsByCode(any())).thenReturn(Mono.just(false));
        when(hubRepo.save(any(AgencyRelayHubEntity.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(organizationCore.registerHub(any())).thenReturn(Mono.just(coreHub));
        when(geoHubs.registerAgencyHub(any())).thenReturn(Mono.empty());
    }

    private AgencyRelayHubService.CreateHubInput input(UUID branch, Double lat, Double lon) {
        return new AgencyRelayHubService.CreateHubInput(tenant, agencyId, branch, kernelAgency,
                "Hub Tongolo", "HUB-TGL", "Douala", "CM", null, null, lat, lon, 40, 48, "Mon-Sat");
    }

    @Test
    @DisplayName("the Kernel agency id is stored and passed to the Core next to the Kernel organization id")
    void passesKernelAgencyIdToTheCore() {
        StepVerifier.create(service.create(input(null, 4.05, 9.70)))
                .assertNext(r -> assertThat(r.kernelAgencyId()).isEqualTo(kernelAgency))
                .verifyComplete();

        ArgumentCaptor<OrganizationCorePort.RegisterHubRequest> req =
                ArgumentCaptor.forClass(OrganizationCorePort.RegisterHubRequest.class);
        verify(organizationCore).registerHub(req.capture());
        assertThat(req.getValue().kernelAgencyId()).isEqualTo(kernelAgency);
        assertThat(req.getValue().kernelOrganizationId()).isEqualTo(kernelOrg);
    }

    @Test
    @DisplayName("a relay point attached to a branch is mirrored in geo-core under its Core id, owned by the Core branch")
    void mirrorOwnedByTheCoreBranch() {
        when(branchRepo.findByIdAndTenantId(branchId, tenant)).thenReturn(Mono.just(
                AgencyBranchEntity.builder().id(branchId).tenantId(tenant).coreBranchId(coreBranch).build()));

        StepVerifier.create(service.create(input(branchId, 4.05, 9.70))).expectNextCount(1).verifyComplete();

        ArgumentCaptor<GeoRelayHubPort.RegisterAgencyHubRequest> req =
                ArgumentCaptor.forClass(GeoRelayHubPort.RegisterAgencyHubRequest.class);
        verify(geoHubs).registerAgencyHub(req.capture());
        assertThat(req.getValue().hubId()).isEqualTo(coreHub);
        assertThat(req.getValue().ownerId()).isEqualTo(coreBranch);
        assertThat(req.getValue().capacitySlots()).isEqualTo(40);
        assertThat(req.getValue().latitude()).isEqualTo(4.05);
    }

    @Test
    @DisplayName("a relay point without a branch is owned by the Core agency, never by nothing (not a POINT relay point)")
    void mirrorOwnedByTheCoreAgencyWhenNoBranch() {
        StepVerifier.create(service.create(input(null, 4.05, 9.70))).expectNextCount(1).verifyComplete();

        ArgumentCaptor<GeoRelayHubPort.RegisterAgencyHubRequest> req =
                ArgumentCaptor.forClass(GeoRelayHubPort.RegisterAgencyHubRequest.class);
        verify(geoHubs).registerAgencyHub(req.capture());
        assertThat(req.getValue().ownerId()).isEqualTo(coreAgency);
    }

    @Test
    @DisplayName("without coordinates nothing is registered in the Core nor in geo-core (as before D-224)")
    void noCoordinatesNoMirror() {
        StepVerifier.create(service.create(input(null, null, null))).expectNextCount(1).verifyComplete();

        verify(organizationCore, never()).registerHub(any());
        verify(geoHubs, never()).registerAgencyHub(any());
    }
}
