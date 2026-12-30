package com.yowyob.tiibntick.core.agency.analytics.application.service;

import com.yowyob.tiibntick.common.exception.TntNotFoundException;
import com.yowyob.tiibntick.core.agency.assignment.adapter.out.persistence.AgencyMissionR2dbcRepository;
import com.yowyob.tiibntick.core.agency.assignment.adapter.out.persistence.entity.AgencyMissionEntity;
import com.yowyob.tiibntick.core.agency.commission.adapter.out.persistence.CommissionRecordR2dbcRepository;
import com.yowyob.tiibntick.core.agency.commission.adapter.out.persistence.entity.CommissionRecordEntity;
import com.yowyob.tiibntick.core.agency.fleet.adapter.out.persistence.AgencyVehicleR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyBranchR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyRelayHubR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.application.service.AgencyAccessGuard;
import com.yowyob.tiibntick.core.agency.org.hubops.adapter.out.persistence.HubParcelRecordR2dbcRepository;
import com.yowyob.tiibntick.core.agency.workforce.adapter.out.persistence.DelivererR2dbcRepository;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AnalyticsServiceTest {

    private final AgencyBranchR2dbcRepository branches = mock(AgencyBranchR2dbcRepository.class);
    private final AgencyRelayHubR2dbcRepository hubs = mock(AgencyRelayHubR2dbcRepository.class);
    private final HubParcelRecordR2dbcRepository parcels = mock(HubParcelRecordR2dbcRepository.class);
    private final DelivererR2dbcRepository deliverers = mock(DelivererR2dbcRepository.class);
    private final AgencyVehicleR2dbcRepository vehicles = mock(AgencyVehicleR2dbcRepository.class);
    private final AgencyMissionR2dbcRepository missions = mock(AgencyMissionR2dbcRepository.class);
    private final CommissionRecordR2dbcRepository commissions = mock(CommissionRecordR2dbcRepository.class);
    private final AgencyAccessGuard access = mock(AgencyAccessGuard.class);
    private final AnalyticsService service =
            new AnalyticsService(branches, hubs, parcels, deliverers, vehicles, missions, commissions, access);

    private final UUID tenant = UUID.randomUUID(), agency = UUID.randomUUID();

    private static AgencyMissionEntity mission(String status) {
        AgencyMissionEntity m = mock(AgencyMissionEntity.class);
        when(m.getStatus()).thenReturn(status);
        return m;
    }

    private static CommissionRecordEntity commission(String status) {
        CommissionRecordEntity c = mock(CommissionRecordEntity.class);
        when(c.getStatus()).thenReturn(status);
        return c;
    }

    @Test
    void theDashboardCountsOnlyActiveMissionsAndCommissionsStillToPay() {
        when(access.requireMember(tenant, agency)).thenReturn(Mono.empty());
        when(branches.findByAgencyIdAndTenantId(agency, tenant)).thenReturn(Flux.empty());
        when(deliverers.findByAgencyIdAndTenantId(agency, tenant)).thenReturn(Flux.empty());
        when(hubs.findByAgencyIdAndTenantId(agency, tenant)).thenReturn(Flux.empty());
        when(vehicles.findByAgencyIdAndTenantId(agency, tenant)).thenReturn(Flux.empty());
        var ms = java.util.List.of(mission("PENDING"), mission("ASSIGNED"), mission("IN_TRANSIT"), mission("DELIVERED"), mission("CANCELLED"), mission(null));
        var cs = java.util.List.of(commission("CALCULATED"), commission("CALCULATED"), commission("PAID"), commission(null));
        when(missions.findByAgencyIdAndTenantId(agency, tenant)).thenReturn(Flux.fromIterable(ms));
        when(commissions.findByAgencyIdAndTenantId(agency, tenant)).thenReturn(Flux.fromIterable(cs));

        StepVerifier.create(service.getAgencyDashboard(tenant, agency)).assertNext(d -> {
            assertThat(d.agencyId()).isEqualTo(agency);
            assertThat(d.activeMissionsCount()).isEqualTo(3);
            assertThat(d.pendingCommissionsCount()).isEqualTo(2);
            assertThat(d.branchesCount()).isZero();
        }).verifyComplete();
    }

    @Test
    void aNonMemberReadsNothing() {
        when(access.requireMember(tenant, agency)).thenReturn(Mono.error(new IllegalStateException("forbidden")));
        StepVerifier.create(service.getAgencyDashboard(tenant, agency)).expectError(IllegalStateException.class).verify();
        StepVerifier.create(service.getAgencyReports(tenant, agency)).expectError(IllegalStateException.class).verify();
        verify(missions, never()).findByAgencyIdAndTenantId(agency, tenant);
    }

    @Test
    void theReportGroupsByStatusAndKeepsAnUnknownBucketForAMissingStatus() {
        when(access.requireMember(tenant, agency)).thenReturn(Mono.empty());
        var ms = java.util.List.of(mission("PENDING"), mission("PENDING"), mission(null));
        var cs = java.util.List.of(commission("PAID"));
        when(missions.findByAgencyIdAndTenantId(agency, tenant)).thenReturn(Flux.fromIterable(ms));
        when(commissions.findByAgencyIdAndTenantId(agency, tenant)).thenReturn(Flux.fromIterable(cs));

        StepVerifier.create(service.getAgencyReports(tenant, agency)).assertNext(r -> {
            assertThat(r.missionsByStatus()).containsEntry("PENDING", 2L).containsEntry("UNKNOWN", 1L);
            assertThat(r.commissionsByStatus()).containsEntry("PAID", 1L);
        }).verifyComplete();
    }

    @Test
    void anUnknownBranchOrHubIsANotFound() {
        UUID id = UUID.randomUUID();
        when(branches.findByIdAndTenantId(id, tenant)).thenReturn(Mono.empty());
        when(hubs.findByIdAndTenantId(id, tenant)).thenReturn(Mono.empty());
        StepVerifier.create(service.getBranchDashboard(tenant, id)).expectError(TntNotFoundException.class).verify();
        StepVerifier.create(service.getHubReports(tenant, id)).expectError(TntNotFoundException.class).verify();
    }
}
