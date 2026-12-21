package com.yowyob.tiibntick.core.roles.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.roles.application.port.in.TntRoleAssignmentResult;
import com.yowyob.tiibntick.core.roles.application.port.out.IPermissionChangeNotifier;
import com.yowyob.tiibntick.core.roles.application.port.out.RoleRepository;
import com.yowyob.tiibntick.core.roles.application.port.out.RoleSyncOutboxRepository;
import com.yowyob.tiibntick.core.roles.application.port.out.UserRoleAssignmentRepository;
import com.yowyob.tiibntick.core.roles.domain.exception.TntRoleException;
import com.yowyob.tiibntick.core.roles.domain.model.Role;
import com.yowyob.tiibntick.core.roles.domain.model.RoleScopeType;
import com.yowyob.tiibntick.core.roles.domain.model.RoleSyncAggregateType;
import com.yowyob.tiibntick.core.roles.domain.model.RoleSyncOperation;
import com.yowyob.tiibntick.core.roles.domain.model.RoleSyncOutboxEntry;
import com.yowyob.tiibntick.core.roles.domain.model.UserRoleAssignment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TntRoleAssignmentServiceTest {

    private static final UUID SYSTEM_TENANT_ID = UUID.randomUUID();
    private static final UUID TENANT_ID = UUID.randomUUID();
    private static final UUID TARGET_USER_ID = UUID.randomUUID();
    private static final UUID SCOPE_ID = UUID.randomUUID();

    @Mock
    private RoleRepository roleRepository;
    @Mock
    private UserRoleAssignmentRepository assignmentRepository;
    @Mock
    private RoleSyncOutboxRepository outboxRepository;
    @Mock
    private TransactionalOperator transactionalOperator;
    @Mock
    private IPermissionChangeNotifier permissionChangeNotifier;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private TntRoleAssignmentService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        service = new TntRoleAssignmentService(
                roleRepository, assignmentRepository, outboxRepository, transactionalOperator, objectMapper,
                SYSTEM_TENANT_ID, permissionChangeNotifier);
        lenient().when(transactionalOperator.transactional(any(Mono.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(assignmentRepository.findByTenantIdAndUserId(any(), any())).thenReturn(Flux.empty());
        lenient().when(assignmentRepository.findKernelAssignmentId(any(), any())).thenReturn(Mono.just(UUID.randomUUID()));
    }

    private Role canonicalRole(String code, RoleScopeType scopeType) {
        return new Role(UUID.randomUUID(), SYSTEM_TENANT_ID, code, code, scopeType, Set.of("some:permission"), false);
    }

    @Test
    void assignRole_unknownRoleCode_shouldError() {
        StepVerifier.create(service.assignRole(TENANT_ID, TARGET_USER_ID, "NOT_A_ROLE", SCOPE_ID))
                .expectErrorSatisfies(err -> {
                    assertThat(err).isInstanceOf(TntRoleException.class);
                    assertThat(((TntRoleException) err).getCode()).isEqualTo("ROLE_UNKNOWN");
                })
                .verify();
    }

    @Test
    void assignRole_agencyScopedRoleWithoutScopeId_shouldError() {
        StepVerifier.create(service.assignRole(TENANT_ID, TARGET_USER_ID, "AGENCY_MANAGER", null))
                .expectErrorSatisfies(err -> {
                    assertThat(err).isInstanceOf(TntRoleException.class);
                    assertThat(((TntRoleException) err).getCode()).isEqualTo("ROLE_MISSING_SCOPE_ID");
                })
                .verify();
    }

    @Test
    void assignRole_agencyScopedRoleWithoutTenantId_goesToTheUniqueTenant() {
        // D-212: no tenant to take from an aggregate -> the unique tenant; the scope (agency id) isolates the space
        Role localRole = canonicalRole("AGENCY_MANAGER", RoleScopeType.AGENCY);
        when(roleRepository.findByTenantId(SYSTEM_TENANT_ID)).thenReturn(Flux.just(localRole));
        ArgumentCaptor<UserRoleAssignment> saved = ArgumentCaptor.forClass(UserRoleAssignment.class);
        when(assignmentRepository.save(saved.capture())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(outboxRepository.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));

        StepVerifier.create(service.assignRole(null, TARGET_USER_ID, "AGENCY_MANAGER", SCOPE_ID))
                .assertNext(r -> assertThat(r.scopeId()).isEqualTo(SCOPE_ID))
                .verifyComplete();
        assertThat(saved.getValue().tenantId()).isEqualTo(SYSTEM_TENANT_ID);
        assertThat(saved.getValue().scopeId()).isEqualTo(SCOPE_ID);
    }

    @Test
    void assignRole_canonicalRoleNotYetSeeded_shouldError() {
        when(roleRepository.findByTenantId(SYSTEM_TENANT_ID)).thenReturn(Flux.empty());

        StepVerifier.create(service.assignRole(TENANT_ID, TARGET_USER_ID, "AGENCY_MANAGER", SCOPE_ID))
                .expectErrorSatisfies(err -> {
                    assertThat(err).isInstanceOf(TntRoleException.class);
                    assertThat(((TntRoleException) err).getCode()).isEqualTo("ROLE_NOT_SEEDED");
                })
                .verify();
    }

    @Test
    void assignRole_success_shouldSaveLocalAssignmentAndEnqueueCorrectOutboxPayload() throws Exception {
        Role localRole = canonicalRole("AGENCY_MANAGER", RoleScopeType.AGENCY);
        when(roleRepository.findByTenantId(SYSTEM_TENANT_ID)).thenReturn(Flux.just(localRole));

        ArgumentCaptor<UserRoleAssignment> assignmentCaptor = ArgumentCaptor.forClass(UserRoleAssignment.class);
        when(assignmentRepository.save(assignmentCaptor.capture()))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        ArgumentCaptor<RoleSyncOutboxEntry> outboxCaptor = ArgumentCaptor.forClass(RoleSyncOutboxEntry.class);
        when(outboxRepository.save(outboxCaptor.capture()))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(service.assignRole(TENANT_ID, TARGET_USER_ID, "AGENCY_MANAGER", SCOPE_ID))
                .assertNext(result -> {
                    assertThat(result.targetUserId()).isEqualTo(TARGET_USER_ID);
                    assertThat(result.roleCode()).isEqualTo("AGENCY_MANAGER");
                    assertThat(result.scopeType()).isEqualTo("AGENCY");
                    assertThat(result.scopeId()).isEqualTo(SCOPE_ID);
                    assertThat(result.assignmentId()).isEqualTo(assignmentCaptor.getValue().id());
                })
                .verifyComplete();

        UserRoleAssignment savedAssignment = assignmentCaptor.getValue();
        assertThat(savedAssignment.tenantId()).isEqualTo(TENANT_ID);
        assertThat(savedAssignment.userId()).isEqualTo(TARGET_USER_ID);
        assertThat(savedAssignment.roleId()).isEqualTo(localRole.id());
        assertThat(savedAssignment.scopeType()).isEqualTo(RoleScopeType.AGENCY);
        assertThat(savedAssignment.scopeId()).isEqualTo(SCOPE_ID);

        RoleSyncOutboxEntry outboxEntry = outboxCaptor.getValue();
        assertThat(outboxEntry.operation()).isEqualTo(RoleSyncOperation.ASSIGN_ROLE);
        assertThat(outboxEntry.aggregateType()).isEqualTo(RoleSyncAggregateType.ASSIGNMENT);
        assertThat(outboxEntry.aggregateId()).isEqualTo(savedAssignment.id());
        assertThat(outboxEntry.tenantId()).isEqualTo(TENANT_ID);

        JsonNode payload = objectMapper.readTree(outboxEntry.payload());
        assertThat(payload.get("userId").asText()).isEqualTo(TARGET_USER_ID.toString());
        assertThat(payload.get("roleCode").asText()).isEqualTo("AGENCY_MANAGER");
        assertThat(payload.get("scopeType").asText()).isEqualTo("AGENCY");
        assertThat(payload.get("scopeId").asText()).isEqualTo(SCOPE_ID.toString());

        verify(transactionalOperator).transactional(any(Mono.class));
    }

    @Test
    void assignRole_alreadyAssigned_isIdempotent_noInsertNoOutboxEntry() {
        // Lot C-20: re-assigning FREELANCER to a returning freelancer used to hit the unique
        // constraint and poison the caller's transaction (HTTP 500 on POST /api/v1/freelancers).
        Role localRole = canonicalRole("FREELANCER", RoleScopeType.TENANT);
        when(roleRepository.findByTenantId(SYSTEM_TENANT_ID)).thenReturn(Flux.just(localRole));
        UserRoleAssignment existing = UserRoleAssignment.assign(
                TENANT_ID, TARGET_USER_ID, localRole.id(), RoleScopeType.TENANT, TENANT_ID);
        when(assignmentRepository.findByTenantIdAndUserId(TENANT_ID, TARGET_USER_ID))
                .thenReturn(Flux.just(existing));

        StepVerifier.create(service.assignRole(TENANT_ID, TARGET_USER_ID, "FREELANCER", TENANT_ID))
                .assertNext(result -> {
                    assertThat(result.assignmentId()).isEqualTo(existing.id());
                    assertThat(result.roleCode()).isEqualTo("FREELANCER");
                })
                .verifyComplete();

        verify(assignmentRepository, org.mockito.Mockito.never()).save(any());
        verify(outboxRepository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void assignRole_sameRoleDifferentScope_stillInserts() {
        Role localRole = canonicalRole("AGENCY_MANAGER", RoleScopeType.AGENCY);
        when(roleRepository.findByTenantId(SYSTEM_TENANT_ID)).thenReturn(Flux.just(localRole));
        when(assignmentRepository.findByTenantIdAndUserId(TENANT_ID, TARGET_USER_ID)).thenReturn(Flux.just(
                UserRoleAssignment.assign(TENANT_ID, TARGET_USER_ID, localRole.id(), RoleScopeType.AGENCY, UUID.randomUUID())));
        when(assignmentRepository.save(any())).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
        when(outboxRepository.save(any())).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(service.assignRole(TENANT_ID, TARGET_USER_ID, "AGENCY_MANAGER", SCOPE_ID))
                .assertNext(result -> assertThat(result.scopeId()).isEqualTo(SCOPE_ID))
                .verifyComplete();

        verify(assignmentRepository).save(any());
    }

    @Test
    void assignRole_tntAdmin_isNeverAPerTenantAssignmentAnyMore() {
        // D-169/D-171: TNT_ADMIN goes to the platform-admin registry (TntAdminThroughRolesApiTest); without it the
        // service refuses rather than writing the former per-tenant row, which grants nothing any more.
        StepVerifier.create(service.assignRole(TENANT_ID, TARGET_USER_ID, "TNT_ADMIN", SCOPE_ID))
                .expectError(IllegalStateException.class)
                .verify();
        verifyNoInteractions(assignmentRepository, outboxRepository);
    }
}
