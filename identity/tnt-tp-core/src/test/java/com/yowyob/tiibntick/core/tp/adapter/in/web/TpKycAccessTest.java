package com.yowyob.tiibntick.core.tp.adapter.in.web;

import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.tp.adapter.in.web.mapper.TntTpWebMapper;
import com.yowyob.tiibntick.core.tp.application.service.TpKycService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Audit 2026-12-25, IDF-001: an identity file is read by its owner and by reviewers, not by any signed-in account. */
@DisplayName("IDF-001 — KYC : propriétaire ou examinateur")
class TpKycAccessTest {

    private final TpKycService service = mock(TpKycService.class);
    private final TpKycController controller = new TpKycController(service, mock(TntTpWebMapper.class));
    private final UUID tenant = UUID.randomUUID();
    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    private TntUserIdentity who(UUID user, String... permissions) {
        return new TntUserIdentity(user, tenant, null, null, null, Set.of(permissions), false);
    }

    @Test
    void aStrangerWithOnlyActorReadCannotReadSomeoneElsesFile() {
        StepVerifier.create(controller.getLatest(who(me, "actor:read"), other)).expectError(AccessDeniedException.class).verify();
        StepVerifier.create(controller.getHistory(who(me, "actor:read"), other)).expectError(AccessDeniedException.class).verify();
        verify(service, never()).getLatestByThirdPartyId(any(), any());
        verify(service, never()).getHistoryByThirdPartyId(any(), any());
    }

    @Test
    void theOwnerAndAReviewerRead() {
        when(service.getLatestByThirdPartyId(tenant, me)).thenReturn(Mono.empty());
        when(service.getHistoryByThirdPartyId(tenant, me)).thenReturn(Flux.empty());
        StepVerifier.create(controller.getLatest(who(me, "actor:read"), me)).verifyComplete();
        StepVerifier.create(controller.getHistory(who(other, "actor:read", "actor:approve"), me)).verifyComplete();
        verify(service).getLatestByThirdPartyId(tenant, me);
    }

    @Test
    void submittingForSomeoneElseNeedsTheReviewerPermission() {
        var request = new com.yowyob.tiibntick.core.tp.adapter.in.web.dto.request.SubmitKycRequest(com.yowyob.tiibntick.core.tp.domain.model.enums.DocumentType.values()[0], "k", null, "n", null);
        StepVerifier.create(controller.submit(who(me, "actor:write"), other, request)).expectError(AccessDeniedException.class).verify();
        verify(service, never()).submit(any());
    }

    @Test
    void selfRecognitionUsesTheAccountOrTheKernelActor() {
        UUID actor = UUID.randomUUID();
        TntUserIdentity w = new TntUserIdentity(me, tenant, actor, null, null, Set.of(), false);
        org.assertj.core.api.Assertions.assertThat(TpKycController.isSelf(w, me)).isTrue();
        org.assertj.core.api.Assertions.assertThat(TpKycController.isSelf(w, actor)).isTrue();
        org.assertj.core.api.Assertions.assertThat(TpKycController.isSelf(w, other)).isFalse();
    }
}
