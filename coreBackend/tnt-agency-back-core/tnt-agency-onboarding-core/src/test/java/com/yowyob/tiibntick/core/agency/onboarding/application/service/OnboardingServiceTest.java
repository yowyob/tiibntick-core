package com.yowyob.tiibntick.core.agency.onboarding.application.service;

import com.yowyob.tiibntick.common.exception.TntConflictException;
import com.yowyob.tiibntick.common.exception.TntNotFoundException;
import com.yowyob.tiibntick.common.exception.TntUnauthorizedException;
import com.yowyob.tiibntick.common.exception.TntValidationException;
import com.yowyob.tiibntick.core.agency.onboarding.adapter.out.clients.AdministrationCorePort;
import com.yowyob.tiibntick.core.agency.onboarding.adapter.out.clients.OnboardingKernelPort;
import com.yowyob.tiibntick.core.agency.onboarding.adapter.out.persistence.OnboardingApplicationR2dbcRepository;
import com.yowyob.tiibntick.core.agency.onboarding.application.mapper.OnboardingMapper;
import com.yowyob.tiibntick.core.agency.onboarding.domain.OnboardingApplication;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyRegistryEntity;
import com.yowyob.tiibntick.core.agency.org.application.service.AgencyRegistryService;
import com.yowyob.tiibntick.core.agency.staff.application.service.StaffMemberService;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OnboardingServiceTest {

    private final OnboardingApplicationR2dbcRepository repo = mock(OnboardingApplicationR2dbcRepository.class);
    private final AgencyRegistryService registry = mock(AgencyRegistryService.class);
    private final StaffMemberService staff = mock(StaffMemberService.class);
    private final OnboardingKernelPort kernel = mock(OnboardingKernelPort.class);
    private final AdministrationCorePort admin = mock(AdministrationCorePort.class);
    private final OnboardingService service = new OnboardingService(repo, registry, staff, kernel, admin);

    private final UUID tenant = UUID.randomUUID(), agency = UUID.randomUUID(), applicant = UUID.randomUUID();

    private OnboardingApplication application(boolean withKernelActor) {
        OnboardingApplication app = OnboardingApplication.submit(UUID.randomUUID(), tenant, agency, applicant, "Agence",
                "Awa Mbarga", "awa@example.org", "+237600000000", "NID-1", "CNI", null, null, null, Instant.now());
        if (withKernelActor) {
            app.linkKernelBusinessActor(UUID.randomUUID(), Instant.now());
        }
        return app;
    }

    private void stored(OnboardingApplication app) {
        when(repo.findByAgencyIdAndTenantId(agency, tenant)).thenReturn(Mono.just(OnboardingMapper.toExistingEntity(app)));
    }

    private AgencyRegistryEntity agencyRow(UUID organization) {
        AgencyRegistryEntity e = new AgencyRegistryEntity();
        e.setId(agency);
        e.setTenantId(tenant);
        e.setName("Agence");
        e.setStatus("PENDING");
        e.setKernelOrganizationId(organization);
        return e;
    }

    @Test
    void anAccountThatAlreadyAppliedCannotApplyAgain() {
        when(repo.findByApplicantUserIdAndTenantId(applicant, tenant))
                .thenReturn(Mono.just(OnboardingMapper.toExistingEntity(application(false))));
        var input = new OnboardingService.SubmitInput(tenant, applicant, "Agence", "SARL", "AG1", "AGENCY", "RC1",
                null, null, null, "Douala", null, "CM", null, null, null, "a@example.org", "+237600000000", null,
                "Awa", "awa@example.org", "+237600000000", null, "CNI", null, null, null, true, true, 24, 1);
        StepVerifier.create(service.submit(input)).expectError(TntConflictException.class).verify();
        verify(registry, never()).register(any());
    }

    @Test
    void onlyTheApplicantCanCompleteTheKernelIdentity() {
        stored(application(false));
        var input = new OnboardingService.LinkKernelIdentityInput(tenant, UUID.randomUUID(), agency, UUID.randomUUID());
        StepVerifier.create(service.completeKernelIdentity(input)).expectError(TntUnauthorizedException.class).verify();
        verify(repo, never()).save(any());
    }

    @Test
    void anIdentityAlreadyReadyIsReturnedAsIsWithoutCallingTheKernel() {
        OnboardingApplication app = application(true);
        stored(app);
        var input = new OnboardingService.LinkKernelIdentityInput(tenant, applicant, agency, null);
        StepVerifier.create(service.completeKernelIdentity(input))
                .assertNext(r -> {
                    assertThat(r.readyForAdminApproval()).isTrue();
                    assertThat(r.kernelBusinessActorId()).isEqualTo(app.getKernelBusinessActorId());
                }).verifyComplete();
        verify(repo, never()).save(any());
    }

    @Test
    void anUnknownApplicationIsANotFound() {
        when(repo.findByAgencyIdAndTenantId(agency, tenant)).thenReturn(Mono.empty());
        StepVerifier.create(service.approve(tenant, agency, UUID.randomUUID())).expectError(TntNotFoundException.class).verify();
        StepVerifier.create(service.getByAgencyId(tenant, agency)).expectError(TntNotFoundException.class).verify();
    }

    @Test
    void theOrganisationCanOnlyBeLinkedByTheApplicantAndAfterTheKernelIdentity() {
        stored(application(false));
        StepVerifier.create(service.linkKernelOrganization(
                        new OnboardingService.LinkKernelOrganizationInput(tenant, applicant, agency, UUID.randomUUID())))
                .expectError(TntValidationException.class).verify();
        StepVerifier.create(service.linkKernelOrganization(
                        new OnboardingService.LinkKernelOrganizationInput(tenant, UUID.randomUUID(), agency, UUID.randomUUID())))
                .expectError(TntUnauthorizedException.class).verify();
        StepVerifier.create(service.linkKernelOrganization(
                        new OnboardingService.LinkKernelOrganizationInput(tenant, applicant, agency, null)))
                .expectError(TntValidationException.class).verify();
    }

    @Test
    void approvingNeedsTheKernelIdentityThenTheKernelOrganisation() {
        stored(application(false));
        StepVerifier.create(service.approve(tenant, agency, UUID.randomUUID())).expectError(TntValidationException.class).verify();

        stored(application(true));
        when(registry.getById(tenant, agency)).thenReturn(Mono.just(agencyRow(null)));
        StepVerifier.create(service.approve(tenant, agency, UUID.randomUUID())).expectError(TntValidationException.class).verify();
        verify(repo, never()).save(any());
    }

    @Test
    void approvingAnAlreadyApprovedApplicationJustReturnsTheAgency() {
        OnboardingApplication app = application(true);
        app.approve(UUID.randomUUID(), Instant.now());
        stored(app);
        when(registry.getById(tenant, agency)).thenReturn(Mono.just(agencyRow(UUID.randomUUID())));
        StepVerifier.create(service.approve(tenant, agency, UUID.randomUUID()))
                .assertNext(a -> assertThat(a.id()).isEqualTo(agency)).verifyComplete();
        verify(repo, never()).save(any());
        verify(registry, never()).activate(any(), any());
    }
}
