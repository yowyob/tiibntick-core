package com.yowyob.tiibntick.core.platformgateway.adapter.in.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.platformgateway.application.port.in.ProxyKernelAuthUseCase;
import com.yowyob.tiibntick.core.platformgateway.domain.model.KernelApiEnvelope;
import com.yowyob.tiibntick.core.platformgateway.domain.model.KernelAuthResult;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The ten auth-controller routes added on 2026-12-13: each one reaches the same Kernel route, with the caller's bearer. */
class PlatformAuthControllerAccountRoutesTest {

    private final ProxyKernelAuthUseCase useCase = mock(ProxyKernelAuthUseCase.class);
    private final PlatformAuthController controller = new PlatformAuthController(useCase);
    private final ObjectMapper mapper = new ObjectMapper();
    private final JsonNode body = mapper.createObjectNode().put("k", "v");
    private final UUID id = UUID.fromString("11111111-2222-3333-4444-555555555555");

    private void kernelAnswers(HttpMethod method, String path) {
        when(useCase.callAuth(eq(method), eq(path), any(), any(), any()))
                .thenReturn(Mono.just(new KernelAuthResult(200, new KernelApiEnvelope(true, null, "ok", null, null))));
    }

    @Test
    void changePassword() {
        kernelAnswers(HttpMethod.POST, "/api/auth/change-password");
        assertThat(controller.changePassword(body, "Bearer a", null).block().getStatusCode().value()).isEqualTo(200);
        verify(useCase).callAuth(HttpMethod.POST, "/api/auth/change-password", body, "Bearer a", null);
    }

    @Test
    void identityMigration() {
        kernelAnswers(HttpMethod.POST, "/api/auth/identity-migration/challenge");
        kernelAnswers(HttpMethod.POST, "/api/auth/identity-migration/confirm");
        controller.identityMigrationChallenge(body, null, null).block();
        controller.identityMigrationConfirm(body, null, null).block();
        verify(useCase).callAuth(HttpMethod.POST, "/api/auth/identity-migration/challenge", body, null, null);
        verify(useCase).callAuth(HttpMethod.POST, "/api/auth/identity-migration/confirm", body, null, null);
    }

    @Test
    void membershipsAndWorkspacesAreReadsWithTheCallersBearer() {
        kernelAnswers(HttpMethod.GET, "/api/auth/me/memberships");
        kernelAnswers(HttpMethod.GET, "/api/auth/me/workspaces");
        kernelAnswers(HttpMethod.GET, "/api/auth/me/workspaces?serviceCode=TNT");
        controller.myMemberships("Bearer a", null).block();
        controller.myWorkspaces(null, "Bearer a", null).block();
        controller.myWorkspaces("TNT", "Bearer a", null).block();
        verify(useCase).callAuth(HttpMethod.GET, "/api/auth/me/memberships", null, "Bearer a", null);
        verify(useCase).callAuth(HttpMethod.GET, "/api/auth/me/workspaces", null, "Bearer a", null);
        verify(useCase).callAuth(HttpMethod.GET, "/api/auth/me/workspaces?serviceCode=TNT", null, "Bearer a", null);
    }

    @Test
    void aServiceCodeThatCouldAddAQueryParameterIsRefusedBeforeAnyCall() {
        assertThatThrownBy(() -> controller.myWorkspaces("TNT&admin=true", "Bearer a", null).block())
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> assertThat(e.getStatusCode().value()).isEqualTo(400));
        verify(useCase, never()).callAuth(any(), any(), any(), any(), any());
    }

    @Test
    void ownedSpaces() {
        kernelAnswers(HttpMethod.POST, "/api/auth/me/spaces");
        kernelAnswers(HttpMethod.POST, "/api/auth/me/spaces/" + id + "/deletion-challenge");
        kernelAnswers(HttpMethod.DELETE, "/api/auth/me/spaces/" + id);
        controller.createMySpace(null, "Bearer a", null).block();
        controller.mySpaceDeletionChallenge(id, "Bearer a", null).block();
        controller.deleteMySpace(id, body, "Bearer a", null).block();
        verify(useCase).callAuth(HttpMethod.POST, "/api/auth/me/spaces", null, "Bearer a", null);
        verify(useCase).callAuth(HttpMethod.POST, "/api/auth/me/spaces/" + id + "/deletion-challenge", null, "Bearer a", null);
        verify(useCase).callAuth(HttpMethod.DELETE, "/api/auth/me/spaces/" + id, body, "Bearer a", null);
    }

    @Test
    void mfaRoutes() {
        kernelAnswers(HttpMethod.POST, "/api/auth/mfa/disable/challenge");
        kernelAnswers(HttpMethod.POST, "/api/auth/users/" + id + "/mfa-exemption");
        controller.mfaDisableChallenge("Bearer a", null).block();
        controller.mfaExemption(id, body, "Bearer admin", null).block();
        verify(useCase).callAuth(HttpMethod.POST, "/api/auth/mfa/disable/challenge", null, "Bearer a", null);
        verify(useCase).callAuth(HttpMethod.POST, "/api/auth/users/" + id + "/mfa-exemption", body, "Bearer admin", null);
    }

    @Test
    void theKernelStatusIsRelayedUnchanged() {
        when(useCase.callAuth(eq(HttpMethod.POST), eq("/api/auth/change-password"), any(), any(), any()))
                .thenReturn(Mono.just(new KernelAuthResult(401, new KernelApiEnvelope(false, null, "no", "UNAUTHORIZED", null))));
        var response = controller.changePassword(body, null, null).block();
        assertThat(response.getStatusCode().value()).isEqualTo(401);
        assertThat(response.getBody().isSuccess()).isFalse();
    }
}
