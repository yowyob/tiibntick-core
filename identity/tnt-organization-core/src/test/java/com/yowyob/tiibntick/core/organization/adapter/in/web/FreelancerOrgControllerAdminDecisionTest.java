package com.yowyob.tiibntick.core.organization.adapter.in.web;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.organization.application.port.in.ManageFreelancerOrgUseCase;
import com.yowyob.tiibntick.core.organization.domain.model.FreelancerOrganization;
import com.yowyob.tiibntick.core.organization.domain.vo.OrganizationId;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** IDF-019: the administrator of a decision is the authenticated one, never a request parameter, and it is journaled. */
class FreelancerOrgControllerAdminDecisionTest {

    private final ManageFreelancerOrgUseCase useCase = mock(ManageFreelancerOrgUseCase.class);
    private final IAdminActionRecorder recorder = mock(IAdminActionRecorder.class);
    @SuppressWarnings("unchecked")
    private final ObjectProvider<IAdminActionRecorder> recorders = mock(ObjectProvider.class);
    private final FreelancerOrgController controller;

    private final UUID admin = UUID.randomUUID();
    private final UUID tenant = UUID.randomUUID();
    private final UUID spoofed = UUID.randomUUID();
    private final UUID orgId = UUID.randomUUID();
    private final TntUserIdentity identity = new TntUserIdentity(admin, tenant, null, null, null, Set.of(), false);

    FreelancerOrgControllerAdminDecisionTest() {
        when(recorders.getIfAvailable()).thenReturn(recorder);
        when(recorder.record(any())).thenReturn(Mono.empty());
        controller = new FreelancerOrgController(useCase, recorders);
    }

    @Test
    void blacklistIsAttributedToTheAuthenticatedAdministratorAndJournaled() {
        FreelancerOrganization org = mock(FreelancerOrganization.class);
        when(useCase.blacklistFreelancerOrg(any(), any())).thenReturn(Mono.just(org));

        StepVerifier.create(controller.blacklist(orgId, identity, spoofed)).expectNext(org).verifyComplete();

        verify(useCase).blacklistFreelancerOrg(eq(OrganizationId.of(orgId)), eq(admin));
        ArgumentCaptor<IAdminActionRecorder.AdminAction> action = ArgumentCaptor.forClass(IAdminActionRecorder.AdminAction.class);
        verify(recorder).record(action.capture());
        assertThat(action.getValue().actorUserId()).isEqualTo(admin);
        assertThat(action.getValue().action()).isEqualTo("FREELANCER_ORG_BLACKLIST");
        assertThat(action.getValue().objectId()).isEqualTo(orgId.toString());
    }

    @Test
    void suspendAndVerifyIgnoreTheSpoofedParameterToo() {
        FreelancerOrganization org = mock(FreelancerOrganization.class);
        when(useCase.suspendFreelancerOrg(any(), any(), any())).thenReturn(Mono.just(org));
        when(useCase.verifyFreelancerOrg(any(), any())).thenReturn(Mono.just(org));

        StepVerifier.create(controller.suspend(orgId, "late payments", identity, spoofed)).expectNext(org).verifyComplete();
        StepVerifier.create(controller.verify(orgId, identity, spoofed)).expectNext(org).verifyComplete();

        verify(useCase).suspendFreelancerOrg(eq(OrganizationId.of(orgId)), eq("late payments"), eq(admin));
        verify(useCase).verifyFreelancerOrg(eq(OrganizationId.of(orgId)), eq(admin));
        ArgumentCaptor<IAdminActionRecorder.AdminAction> actions = ArgumentCaptor.forClass(IAdminActionRecorder.AdminAction.class);
        verify(recorder, times(2)).record(actions.capture());
        assertThat(actions.getAllValues()).extracting(IAdminActionRecorder.AdminAction::action)
                .containsExactly("FREELANCER_ORG_SUSPEND", "FREELANCER_ORG_VERIFY");
        assertThat(actions.getAllValues().get(0).reason()).isEqualTo("late payments");
    }
}
