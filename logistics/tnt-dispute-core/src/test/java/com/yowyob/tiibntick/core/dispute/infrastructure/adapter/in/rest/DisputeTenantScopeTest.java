package com.yowyob.tiibntick.core.dispute.infrastructure.adapter.in.rest;

import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.dispute.application.port.inbound.IDisputeCommandUseCase;
import com.yowyob.tiibntick.core.dispute.application.port.inbound.IDisputeQueryUseCase;
import com.yowyob.tiibntick.core.dispute.application.port.outbound.IDisputeParcelPort;
import com.yowyob.tiibntick.core.dispute.application.command.OpenDisputeCommand;
import com.yowyob.tiibntick.core.dispute.domain.model.Dispute;
import com.yowyob.tiibntick.core.dispute.domain.model.DisputeId;
import com.yowyob.tiibntick.core.dispute.domain.model.DisputeReference;
import com.yowyob.tiibntick.core.dispute.domain.enums.*;
import com.yowyob.tiibntick.core.dispute.infrastructure.adapter.in.rest.dto.request.DisputeRequests;
import com.yowyob.tiibntick.core.roles.domain.model.TntPermission;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Which tenant a dispute request runs in: a participant and a platform administrator reach a dispute by its identity
 * (its own tenant), a tenant's manager stays in the tenant of their token.
 */
@DisplayName("Disputes — tenant routing (Go parties never give a tenant)")
class DisputeTenantScopeTest {

    private static final UUID TOKEN_TENANT = UUID.randomUUID();
    private static final UUID DISPUTE_TENANT = UUID.randomUUID();

    private final IDisputeQueryUseCase queries = mock(IDisputeQueryUseCase.class);

    private static TntUserIdentity user(Set<String> permissions) {
        return new TntUserIdentity(UUID.randomUUID(), TOKEN_TENANT, UUID.randomUUID(), null, null, permissions, false);
    }

    private static final TntUserIdentity PARTY = user(Set.of("dispute:create", "dispute:read"));
    private static final TntUserIdentity MANAGER = user(Set.of("dispute:read", "dispute:resolve"));
    private static final TntUserIdentity PLATFORM_ADMIN =
            user(Set.of("dispute:read", "dispute:resolve", TntPermission.TNT_PLATFORM_ADMIN));

    @Test
    @DisplayName("a participant reads without any tenant limit; a manager is limited to their token tenant; the platform admin to none")
    void readScope() {
        assertThat(DisputeTenantScope.readScope(PARTY)).isNull();
        assertThat(DisputeTenantScope.readScope(MANAGER)).isEqualTo(TOKEN_TENANT.toString());
        assertThat(DisputeTenantScope.readScope(PLATFORM_ADMIN)).isNull();
        assertThat(DisputeTenantScope.orgScope(PARTY)).isNull();
        assertThat(DisputeTenantScope.orgScope(MANAGER)).isEqualTo(TOKEN_TENANT.toString());
    }

    @Test
    @DisplayName("a command by a participant or the platform admin runs in the dispute's own tenant; a manager's stays in theirs")
    void commandTenant() {
        when(queries.findTenantId(any())).thenReturn(Mono.just(DISPUTE_TENANT.toString()));

        StepVerifier.create(DisputeTenantScope.commandTenant(PARTY, queries, UUID.randomUUID().toString()))
                .expectNext(DISPUTE_TENANT.toString()).verifyComplete();
        StepVerifier.create(DisputeTenantScope.commandTenant(PLATFORM_ADMIN, queries, UUID.randomUUID().toString()))
                .expectNext(DISPUTE_TENANT.toString()).verifyComplete();
        StepVerifier.create(DisputeTenantScope.commandTenant(MANAGER, queries, UUID.randomUUID().toString()))
                .expectNext(TOKEN_TENANT.toString()).verifyComplete();
    }

    @Test
    @DisplayName("an unknown dispute falls back to the caller's tenant (and then is simply not found)")
    void unknownDisputeFallsBack() {
        when(queries.findTenantId(any())).thenReturn(Mono.empty());
        StepVerifier.create(DisputeTenantScope.commandTenant(PARTY, queries, UUID.randomUUID().toString()))
                .expectNext(TOKEN_TENANT.toString()).verifyComplete();
    }

    @Test
    @DisplayName("a dispute opened by a party is stored under the tenant of the delivery, not under the token's")
    void openedUnderTheDeliveryTenant() {
        IDisputeCommandUseCase commands = mock(IDisputeCommandUseCase.class);
        IDisputeParcelPort parcels = mock(IDisputeParcelPort.class);
        String mission = UUID.randomUUID().toString();
        when(parcels.resolveTenant(mission)).thenReturn(Mono.just(DISPUTE_TENANT.toString()));
        when(parcels.resolveParcel(any(), any(), any())).thenReturn(Mono.empty());
        Dispute opened = Dispute.open(new OpenDisputeCommand(DISPUTE_TENANT.toString(), PARTY.actorId().toString(),
                ClaimantType.CLIENT, "resp", RespondentType.FREELANCER, DisputeCause.PACKAGE_DAMAGED,
                DisputeCategory.MISSION_GO, DisputePriority.HIGH, mission, "pkg", "TKG", "desc", null, null, false),
                DisputeReference.forSequence(1));
        when(commands.openDispute(any())).thenReturn(Mono.just(opened));

        DisputeController controller = new DisputeController(commands, queries);
        controller.setParcels(parcels);
        controller.setParticipation((tenant, m, actor, org) -> Mono.just(DISPUTE_TENANT.toString().equals(tenant)));

        var request = new DisputeRequests.OpenDisputeRequest("PACKAGE_DAMAGED", "MISSION_GO", "HIGH",
                PARTY.actorId().toString(), "CLIENT", "resp", "FREELANCER", mission, "pkg", "TKG", "desc", null, null,
                false);
        StepVerifier.create(controller.openDispute(PARTY, request)).expectNextCount(1).verifyComplete();

        ArgumentCaptor<OpenDisputeCommand> captor = ArgumentCaptor.forClass(OpenDisputeCommand.class);
        verify(commands).openDispute(captor.capture());
        assertThat(captor.getValue().tenantId()).isEqualTo(DISPUTE_TENANT.toString());
    }

    @Test
    @DisplayName("a manager opening a dispute keeps their own tenant even when the delivery is another tenant's")
    void managerKeepsOwnTenant() {
        IDisputeCommandUseCase commands = mock(IDisputeCommandUseCase.class);
        IDisputeParcelPort parcels = mock(IDisputeParcelPort.class);
        String mission = UUID.randomUUID().toString();
        when(parcels.resolveTenant(mission)).thenReturn(Mono.just(DISPUTE_TENANT.toString()));
        when(commands.openDispute(any())).thenReturn(Mono.empty());

        DisputeController controller = new DisputeController(commands, queries);
        controller.setParcels(parcels);
        var request = new DisputeRequests.OpenDisputeRequest("PACKAGE_DAMAGED", "MISSION_GO", "HIGH",
                MANAGER.actorId().toString(), "CLIENT", "resp", "FREELANCER", mission, "pkg", "TKG", "desc", null, null,
                false);
        StepVerifier.create(controller.openDispute(MANAGER, request)).verifyComplete();

        ArgumentCaptor<OpenDisputeCommand> captor = ArgumentCaptor.forClass(OpenDisputeCommand.class);
        verify(commands).openDispute(captor.capture());
        assertThat(captor.getValue().tenantId()).isEqualTo(TOKEN_TENANT.toString());
    }
}
