package com.yowyob.tiibntick.core.platformgateway.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.platformgateway.application.port.out.IApiKeyRepository;
import com.yowyob.tiibntick.core.platformgateway.application.port.out.IApiKeyRotationRepository;
import com.yowyob.tiibntick.core.platformgateway.application.port.out.IClientAuditLogRepository;
import com.yowyob.tiibntick.core.platformgateway.application.port.out.IClientPermissionRepository;
import com.yowyob.tiibntick.core.platformgateway.application.port.out.IPlatformClientRepository;
import com.yowyob.tiibntick.core.platformgateway.domain.model.ApiKey;
import com.yowyob.tiibntick.core.platformgateway.domain.model.ApiKeyStatus;
import com.yowyob.tiibntick.core.platformgateway.domain.model.ClientPermission;
import com.yowyob.tiibntick.core.platformgateway.domain.model.ClientStatus;
import com.yowyob.tiibntick.core.platformgateway.domain.model.Environment;
import com.yowyob.tiibntick.core.platformgateway.domain.model.PlatformClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** IDF-006 (b): every administrator mutation of a platform client reaches the immutable journal. */
class PlatformClientAdminJournalTest {

    private final IPlatformClientRepository clients = mock(IPlatformClientRepository.class);
    private final IApiKeyRepository keys = mock(IApiKeyRepository.class);
    private final IClientPermissionRepository permissions = mock(IClientPermissionRepository.class);
    private final IApiKeyRotationRepository rotations = mock(IApiKeyRotationRepository.class);
    private final PlatformClientAuthenticationService auth = mock(PlatformClientAuthenticationService.class);
    private final IAdminActionRecorder journal = mock(IAdminActionRecorder.class);
    private PlatformClientAdminService service;

    private final UUID admin = UUID.randomUUID();
    private final UUID clientDbId = UUID.randomUUID();
    private final PlatformClient client = new PlatformClient(clientDbId, "cid-1", "n", "GO", Environment.PROD,
            ClientStatus.ACTIVE, null, null, Instant.now(), Instant.now(), "t", "t");

    @BeforeEach
    void setUp() {
        service = new PlatformClientAdminService(clients, keys, permissions, rotations,
                mock(IClientAuditLogRepository.class), new ApiKeyHashingService(), new PlatformScopeRegistry(), auth,
                null, journal);
        when(journal.record(any())).thenReturn(Mono.empty());
        when(clients.findById(clientDbId)).thenReturn(Mono.just(client));
        when(keys.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(rotations.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(permissions.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(permissions.deleteByPlatformClientId(clientDbId)).thenReturn(Mono.empty());
    }

    private IAdminActionRecorder.AdminAction lastAction() {
        ArgumentCaptor<IAdminActionRecorder.AdminAction> c = ArgumentCaptor.forClass(IAdminActionRecorder.AdminAction.class);
        verify(journal, org.mockito.Mockito.atLeastOnce()).record(c.capture());
        List<IAdminActionRecorder.AdminAction> all = c.getAllValues();
        return all.get(all.size() - 1);
    }

    @Test
    void replacingScopesKeepsThePreviousScopesInTheJournal() {
        when(permissions.findByPlatformClientId(clientDbId)).thenReturn(Flux.just(
                new ClientPermission(UUID.randomUUID(), clientDbId, "*", Instant.now(), "t")));

        StepVerifier.create(service.replaceScopes(clientDbId, Set.of("AUTH:*", "SSO:*"), admin.toString())).verifyComplete();

        IAdminActionRecorder.AdminAction action = lastAction();
        assertThat(action.action()).isEqualTo("PLATFORM_SCOPES_REPLACE");
        assertThat(action.actorUserId()).isEqualTo(admin);
        assertThat(action.details()).containsEntry("previous", "*").containsEntry("new", "AUTH:*,SSO:*");
    }

    @Test
    void issuingAKeyIsJournaledWithoutItsSecret() {
        StepVerifier.create(service.issueApiKey(clientDbId, null, admin.toString())).assertNext(issued ->
                assertThat(lastAction().toString()).doesNotContain(issued.plaintextSecret())).verifyComplete();

        assertThat(lastAction().action()).isEqualTo("PLATFORM_KEY_ISSUE");
    }

    @Test
    void revokingAKeyIsJournaledWithItsReason() {
        ApiKey key = new ApiKey(UUID.randomUUID(), clientDbId, "pre", "hash", ApiKeyStatus.ACTIVE, null, null,
                Instant.now(), null, null, null);
        when(keys.findById(key.id())).thenReturn(Mono.just(key));

        StepVerifier.create(service.revokeApiKey(key.id(), "leaked in a log", admin.toString())).verifyComplete();

        IAdminActionRecorder.AdminAction action = lastAction();
        assertThat(action.action()).isEqualTo("PLATFORM_KEY_REVOKE");
        assertThat(action.reason()).isEqualTo("leaked in a log");
        assertThat(action.objectId()).isEqualTo(key.id().toString());
    }

    @Test
    void rotatingAKeyIsJournaled() {
        ApiKey key = new ApiKey(UUID.randomUUID(), clientDbId, "pre", "hash", ApiKeyStatus.ACTIVE, null, null,
                Instant.now(), null, null, null);
        when(keys.findById(key.id())).thenReturn(Mono.just(key));

        StepVerifier.create(service.rotateApiKey(key.id(), Duration.ofHours(2), "scheduled", admin.toString()))
                .expectNextCount(1).verifyComplete();

        assertThat(lastAction().action()).isEqualTo("PLATFORM_KEY_ROTATE");
        assertThat(lastAction().reason()).isEqualTo("scheduled");
    }

    @Test
    void anActionWithoutAnAccountIdentityIsStillDoneButNotJournaled() {
        ApiKey key = new ApiKey(UUID.randomUUID(), clientDbId, "pre", "hash", ApiKeyStatus.ACTIVE, null, null,
                Instant.now(), null, null, null);
        when(keys.findById(key.id())).thenReturn(Mono.just(key));

        StepVerifier.create(service.revokeApiKey(key.id(), "x", "not-a-uuid")).verifyComplete();

        verify(keys).save(any());
        org.mockito.Mockito.verifyNoInteractions(journal);
    }
}
