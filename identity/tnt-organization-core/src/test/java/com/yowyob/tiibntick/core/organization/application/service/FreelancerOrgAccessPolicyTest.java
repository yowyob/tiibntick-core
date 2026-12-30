package com.yowyob.tiibntick.core.organization.application.service;

import com.yowyob.tiibntick.core.auth.application.port.in.ResolveCurrentUserUseCase;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.roles.application.service.TntPermissionEvaluator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
@DisplayName("FreelancerOrgAccessPolicy — the caller must be the owner or the invited deliverer")
class FreelancerOrgAccessPolicyTest {

    @Mock
    private ResolveCurrentUserUseCase currentUser;

    @Mock
    private TntPermissionEvaluator permissions;

    private FreelancerOrgAccessPolicy policy;

    @BeforeEach
    void setUp() {
        policy = new FreelancerOrgAccessPolicy(currentUser, permissions);
        lenient().when(permissions.canFromCurrentContext("freelancer-org-admin", "manage"))
                .thenReturn(Mono.just(false));
    }

    private void caller(UUID userId, UUID actorId) {
        lenient().when(currentUser.resolveCurrentContext()).thenReturn(Mono.just(
                TntSecurityContext.builder().userId(userId).kernelActorId(actorId).authenticated(true).build()));
    }

    @Test
    @DisplayName("the Kernel actor id does not identify the person any more: only the account id does (D-259)")
    void theKernelActorIdIsNotTheOwner() {
        UUID owner = UUID.randomUUID();
        caller(UUID.randomUUID(), owner);
        StepVerifier.create(policy.requireActor(owner))
                .expectErrorMatches(e -> e instanceof ResponseStatusException r && r.getStatusCode().value() == 403)
                .verify();
    }

    @Test
    @DisplayName("the owner, recognised by its Kernel user id, passes")
    void ownerByUserId() {
        UUID owner = UUID.randomUUID();
        caller(owner, null);
        StepVerifier.create(policy.requireActor(owner)).verifyComplete();
    }

    @Test
    @DisplayName("another freelancer is refused with 403")
    void strangerIsRefused() {
        caller(UUID.randomUUID(), UUID.randomUUID());
        StepVerifier.create(policy.requireActor(UUID.randomUUID()))
                .expectErrorMatches(e -> e instanceof ResponseStatusException r && r.getStatusCode().value() == 403)
                .verify();
    }

    @Test
    @DisplayName("a missing owner id never matches a caller without actor id")
    void missingOwnerNeverMatches() {
        caller(UUID.randomUUID(), null);
        StepVerifier.create(policy.requireActor(null))
                .expectError(ResponseStatusException.class)
                .verify();
    }

    @Test
    @DisplayName("the platform administrator acts on behalf of anybody")
    void administratorPasses() {
        when(permissions.canFromCurrentContext("freelancer-org-admin", "manage")).thenReturn(Mono.just(true));
        StepVerifier.create(policy.requireActor(UUID.randomUUID())).verifyComplete();
    }

    private static <T> org.mockito.stubbing.OngoingStubbing<T> when(T call) {
        return org.mockito.Mockito.when(call);
    }
}
