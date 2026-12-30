package com.yowyob.tiibntick.core.platformgateway.application.service;

import com.yowyob.tiibntick.core.platformgateway.application.port.out.IApiKeyRepository;
import com.yowyob.tiibntick.core.platformgateway.application.port.out.IClientPermissionRepository;
import com.yowyob.tiibntick.core.platformgateway.application.port.out.IPlatformClientRepository;
import com.yowyob.tiibntick.core.platformgateway.config.TntPlatformGatewayProperties;
import com.yowyob.tiibntick.core.platformgateway.domain.exception.TntPlatformGatewayException;
import com.yowyob.tiibntick.core.platformgateway.domain.model.ApiKey;
import com.yowyob.tiibntick.core.platformgateway.domain.model.ApiKeyStatus;
import com.yowyob.tiibntick.core.platformgateway.domain.model.ClientPermission;
import com.yowyob.tiibntick.core.platformgateway.domain.model.ClientStatus;
import com.yowyob.tiibntick.core.platformgateway.domain.model.Environment;
import com.yowyob.tiibntick.core.platformgateway.domain.model.PlatformClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** IDF-006 (a): the authentication of the platform backends, the most sensitive entry point of the Core. */
class PlatformClientAuthenticationServiceTest {

    private final IPlatformClientRepository clients = mock(IPlatformClientRepository.class);
    private final IApiKeyRepository keys = mock(IApiKeyRepository.class);
    private final IClientPermissionRepository permissions = mock(IClientPermissionRepository.class);
    private final ApiKeyHashingService hashing = new ApiKeyHashingService();
    private PlatformClientAuthenticationService service;

    private final UUID id = UUID.randomUUID();
    private final String raw = hashing.generateRawKey();

    @BeforeEach
    void setUp() {
        service = new PlatformClientAuthenticationService(clients, keys, permissions, hashing,
                new TntPlatformGatewayProperties());
        when(keys.markLastUsed(any(), any())).thenReturn(Mono.empty());
        when(permissions.findByPlatformClientId(id)).thenReturn(Flux.just(
                new ClientPermission(UUID.randomUUID(), id, "AUTH:*", Instant.now(), "t")));
    }

    private PlatformClient client(ClientStatus status) {
        return new PlatformClient(id, "go-prod-1", "Go", "GO", Environment.PROD, status, null, null,
                Instant.now(), Instant.now(), "t", "t");
    }

    private ApiKey key(String secret, ApiKeyStatus status, Instant expiresAt) {
        return new ApiKey(UUID.randomUUID(), id, hashing.prefixOf(secret), hashing.hash(secret), status, expiresAt,
                null, Instant.now(), null, null, null);
    }

    private void given(ClientStatus status, ApiKey... stored) {
        when(clients.findByClientId("go-prod-1")).thenReturn(Mono.just(client(status)));
        when(keys.findAllByPlatformClientId(id)).thenReturn(Flux.just(stored));
    }

    @Test
    @DisplayName("an active key authenticates the client with its scopes")
    void validKey() {
        given(ClientStatus.ACTIVE, key(raw, ApiKeyStatus.ACTIVE, null));
        StepVerifier.create(service.authenticate("go-prod-1", raw)).assertNext(app -> {
            assertThat(app.clientId()).isEqualTo("go-prod-1");
            assertThat(app.scopes()).containsExactly("AUTH:*");
        }).verifyComplete();
    }

    @Test
    @DisplayName("a wrong key, an expired key, a revoked key and a missing credential are all refused the same way")
    void refusals() {
        given(ClientStatus.ACTIVE,
                key(raw, ApiKeyStatus.ACTIVE, Instant.now().minusSeconds(5)),
                key(hashing.generateRawKey(), ApiKeyStatus.REVOKED, null));
        StepVerifier.create(service.authenticate("go-prod-1", raw)).expectError(TntPlatformGatewayException.class).verify();
        StepVerifier.create(service.authenticate("go-prod-1", "tnt_wrong")).expectError(TntPlatformGatewayException.class).verify();
        StepVerifier.create(service.authenticate("go-prod-1", null)).expectError(TntPlatformGatewayException.class).verify();
        StepVerifier.create(service.authenticate(null, raw)).expectError(TntPlatformGatewayException.class).verify();
    }

    @Test
    @DisplayName("a revoked key is not even looked up as a candidate: only ACTIVE and ROTATING keys are kept")
    void revokedKeyIsNotACandidate() {
        String revokedSecret = hashing.generateRawKey();
        given(ClientStatus.ACTIVE, key(revokedSecret, ApiKeyStatus.REVOKED, null));
        StepVerifier.create(service.authenticate("go-prod-1", revokedSecret))
                .expectError(TntPlatformGatewayException.class).verify();
    }

    @Test
    @DisplayName("the old key still works during its grace window and stops with it; the new one works throughout")
    void rotationGraceWindow() {
        String newSecret = hashing.generateRawKey();
        given(ClientStatus.ACTIVE,
                key(raw, ApiKeyStatus.ROTATING, Instant.now().plus(Duration.ofHours(1))),
                key(newSecret, ApiKeyStatus.ACTIVE, null));
        StepVerifier.create(service.authenticate("go-prod-1", raw)).expectNextCount(1).verifyComplete();
        StepVerifier.create(service.authenticate("go-prod-1", newSecret)).expectNextCount(1).verifyComplete();

        service.invalidate("go-prod-1");
        given(ClientStatus.ACTIVE, key(raw, ApiKeyStatus.ROTATING, Instant.now().minusSeconds(1)),
                key(newSecret, ApiKeyStatus.ACTIVE, null));
        StepVerifier.create(service.authenticate("go-prod-1", raw)).expectError(TntPlatformGatewayException.class).verify();
        StepVerifier.create(service.authenticate("go-prod-1", newSecret)).expectNextCount(1).verifyComplete();
    }

    @Test
    @DisplayName("a suspended or decommissioned client is refused even with a valid key")
    void inactiveClient() {
        given(ClientStatus.DECOMMISSIONED, key(raw, ApiKeyStatus.ACTIVE, null));
        StepVerifier.create(service.authenticate("go-prod-1", raw)).expectError(TntPlatformGatewayException.class).verify();
    }

    @Test
    @DisplayName("an unknown client id costs one registry read, then none for a few seconds (negative cache)")
    void unknownClientIsRemembered() {
        when(clients.findByClientId("ghost")).thenReturn(Mono.empty());
        for (int i = 0; i < 5; i++) {
            StepVerifier.create(service.authenticate("ghost", raw)).expectError(TntPlatformGatewayException.class).verify();
        }
        verify(clients, times(1)).findByClientId("ghost");
        verify(keys, never()).findAllByPlatformClientId(any());
    }

    @Test
    @DisplayName("invalidating a client forgets both its cached keys and its unknown status")
    void invalidateForgetsUnknown() {
        when(clients.findByClientId("go-prod-1")).thenReturn(Mono.empty());
        StepVerifier.create(service.authenticate("go-prod-1", raw)).expectError(TntPlatformGatewayException.class).verify();

        given(ClientStatus.ACTIVE, key(raw, ApiKeyStatus.ACTIVE, null));
        service.invalidate("go-prod-1");
        StepVerifier.create(service.authenticate("go-prod-1", raw)).expectNextCount(1).verifyComplete();
    }
}
