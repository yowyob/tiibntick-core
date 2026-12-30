package com.yowyob.tiibntick.core.platformgateway.application.service;

import com.yowyob.tiibntick.core.platformgateway.application.port.out.IApiKeyRepository;
import com.yowyob.tiibntick.core.platformgateway.application.port.out.IApiKeyRotationRepository;
import com.yowyob.tiibntick.core.platformgateway.application.port.out.IClientAuditLogRepository;
import com.yowyob.tiibntick.core.platformgateway.application.port.out.IClientPermissionRepository;
import com.yowyob.tiibntick.core.platformgateway.application.port.out.IPlatformClientRepository;
import com.yowyob.tiibntick.core.platformgateway.domain.exception.TntPlatformGatewayException;
import com.yowyob.tiibntick.core.platformgateway.domain.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Audit 2026-12-25, IDF-003: a revoked key is never brought back by a rotation; a decommissioned client stays so. */
@DisplayName("IDF-003 — machine à états des clients et des clés")
class ApiKeyRotationStateTest {

    IPlatformClientRepository clients = mock(IPlatformClientRepository.class);
    IApiKeyRepository keys = mock(IApiKeyRepository.class);
    IApiKeyRotationRepository rotations = mock(IApiKeyRotationRepository.class);
    ApiKeyHashingService hashing = mock(ApiKeyHashingService.class);
    PlatformClientAuthenticationService auth = mock(PlatformClientAuthenticationService.class);
    PlatformClientAdminService service;

    final UUID clientDbId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new PlatformClientAdminService(clients, keys, mock(IClientPermissionRepository.class), rotations,
                mock(IClientAuditLogRepository.class), hashing, mock(PlatformScopeRegistry.class), auth);
        when(hashing.generateRawKey()).thenReturn("raw");
        when(hashing.prefixOf(any())).thenReturn("pre");
        when(hashing.hash(any())).thenReturn("hash");
        when(keys.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(rotations.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
    }

    private PlatformClient client(ClientStatus status) {
        return new PlatformClient(clientDbId, "cid", "n", "GO", Environment.valueOf(Environment.values()[0].name()),
                status, null, null, Instant.now(), Instant.now(), "t", "t");
    }

    private ApiKey key(ApiKeyStatus status) {
        return new ApiKey(UUID.randomUUID(), clientDbId, "pre", "hash", status, null, null, Instant.now(), null, null, null);
    }

    @Test
    void aRevokedKeyCannotBeRotated() {
        ApiKey revoked = key(ApiKeyStatus.REVOKED);
        when(keys.findById(revoked.id())).thenReturn(Mono.just(revoked));
        when(clients.findById(clientDbId)).thenReturn(Mono.just(client(ClientStatus.ACTIVE)));
        StepVerifier.create(service.rotateApiKey(revoked.id(), Duration.ofHours(1), "r", "t"))
                .expectErrorMatches(e -> e instanceof TntPlatformGatewayException g && g.getCode().equals("PLATFORM_INVALID_STATE"))
                .verify();
        verify(keys, never()).save(any());
    }

    @Test
    void anActiveKeyIsRotated() {
        ApiKey active = key(ApiKeyStatus.ACTIVE);
        when(keys.findById(active.id())).thenReturn(Mono.just(active));
        when(clients.findById(clientDbId)).thenReturn(Mono.just(client(ClientStatus.ACTIVE)));
        StepVerifier.create(service.rotateApiKey(active.id(), Duration.ofHours(1), "r", "t")).expectNextCount(1).verifyComplete();
        verify(keys, times(2)).save(any());
    }

    @Test
    void theGraceWindowIsBounded() {
        StepVerifier.create(service.rotateApiKey(UUID.randomUUID(), Duration.ofDays(400), "r", "t"))
                .expectError(TntPlatformGatewayException.class).verify();
        StepVerifier.create(service.rotateApiKey(UUID.randomUUID(), Duration.ofHours(-1), "r", "t"))
                .expectError(TntPlatformGatewayException.class).verify();
    }

    @Test
    void noKeyIsIssuedOrRotatedForADecommissionedClient() {
        when(clients.findById(clientDbId)).thenReturn(Mono.just(client(ClientStatus.DECOMMISSIONED)));
        StepVerifier.create(service.issueApiKey(clientDbId, null, "t")).expectError(TntPlatformGatewayException.class).verify();
        ApiKey active = key(ApiKeyStatus.ACTIVE);
        when(keys.findById(active.id())).thenReturn(Mono.just(active));
        StepVerifier.create(service.rotateApiKey(active.id(), null, "r", "t")).expectError(TntPlatformGatewayException.class).verify();
    }

    @Test
    void aDecommissionedClientCannotBeReactivated() {
        when(clients.findById(clientDbId)).thenReturn(Mono.just(client(ClientStatus.DECOMMISSIONED)));
        StepVerifier.create(service.updateClient(clientDbId, null, null, null, ClientStatus.ACTIVE, "t"))
                .expectError(TntPlatformGatewayException.class).verify();
        verify(clients, never()).save(any());
    }

    @Test
    void anExpiryInThePastIsRefused() {
        StepVerifier.create(service.issueApiKey(clientDbId, Instant.now().minusSeconds(60), "t"))
                .expectError(TntPlatformGatewayException.class).verify();
    }
}
