package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IHandoverAttemptJournal;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IHandoverAttemptStore;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.HandoverStep;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

/** Manual unblocking of a handover step by the administrator: reason mandatory, journaled, unknown step reported (D-269). */
@DisplayName("Handover supervision — unblock")
class HandoverAdminControllerWebTest {

    private final UUID admin = UUID.randomUUID(), tenant = UUID.randomUUID(), delivery = UUID.randomUUID();
    private final IHandoverAttemptStore attempts = mock(IHandoverAttemptStore.class);
    private final IAdminActionRecorder journal = mock(IAdminActionRecorder.class);
    private final IHandoverAttemptJournal attemptJournal = mock(IHandoverAttemptJournal.class);

    private WebTestClient web() {
        TntUserIdentity who = new TntUserIdentity(admin, tenant, null, null, null, java.util.Set.of(), false);
        return WebTestClient.bindToController(new HandoverAdminController(attempts, journal, attemptJournal))
                .controllerAdvice(new GlobalExceptionHandler())
                .argumentResolvers(cfg -> cfg.addCustomResolver(new IdentityResolver(who)))
                .build();
    }

    @Test
    void unblockingJournalsTheActionWithItsReason() {
        when(attempts.unblock(delivery, HandoverStep.RELAY_DEPOSIT)).thenReturn(Mono.just(true));
        when(journal.record(any())).thenReturn(Mono.empty());

        web().post().uri("/api/v1/admin/handover-alerts/{d}/RELAY_DEPOSIT/unblock", delivery)
                .bodyValue(Map.of("reason", "Livreur vérifié au téléphone")).exchange().expectStatus().is2xxSuccessful();

        verify(journal).record(argThat(a -> a.action().equals("HANDOVER_UNBLOCK") && a.actorUserId().equals(admin)
                && a.objectId().equals(delivery.toString()) && a.reason().equals("Livreur vérifié au téléphone")));
    }

    @Test
    void withoutAReasonNothingChanges() {
        web().post().uri("/api/v1/admin/handover-alerts/{d}/PICKUP/unblock", delivery)
                .bodyValue(Map.of("reason", " ")).exchange()
                .expectStatus().isBadRequest().expectBody().jsonPath("$.code").isEqualTo("REASON_REQUIRED");

        verify(attempts, never()).unblock(any(), any());
        verify(journal, never()).record(any());
    }

    @Test
    void aStepWithoutFailuresIsReportedNotJournaled() {
        when(attempts.unblock(delivery, HandoverStep.PICKUP)).thenReturn(Mono.just(false));

        web().post().uri("/api/v1/admin/handover-alerts/{d}/PICKUP/unblock", delivery)
                .bodyValue(Map.of("reason", "Vérification")).exchange()
                .expectStatus().isNotFound().expectBody().jsonPath("$.code").isEqualTo("HANDOVER_STEP_NOT_FOUND");

        verify(journal, never()).record(any());
    }

    @Test
    void theJournalIsReadWithItsFiltersAndCarriesNoCode() {
        UUID actor = UUID.randomUUID();
        when(attemptJournal.find(any())).thenReturn(reactor.core.publisher.Flux.just(new IHandoverAttemptJournal.Entry(
                UUID.randomUUID(), java.time.Instant.parse("2026-12-25T10:00:00Z"), delivery, tenant,
                HandoverStep.RELAY_EXIT, IHandoverAttemptJournal.Outcome.WRONG_CODE, actor)));

        web().get().uri("/api/v1/admin/handover-alerts/journal?deliveryId={d}&step=RELAY_EXIT&outcome=WRONG_CODE&limit=20",
                        delivery).exchange()
                .expectStatus().isOk().expectBody()
                .jsonPath("$[0].step").isEqualTo("RELAY_EXIT").jsonPath("$[0].outcome").isEqualTo("WRONG_CODE")
                .jsonPath("$[0].actorUserId").isEqualTo(actor.toString())
                .jsonPath("$[0].code").doesNotExist().jsonPath("$[0].codeHash").doesNotExist();

        verify(attemptJournal).find(argThat(q -> delivery.equals(q.deliveryId()) && q.step() == HandoverStep.RELAY_EXIT
                && q.outcome() == IHandoverAttemptJournal.Outcome.WRONG_CODE && q.limit() == 20 && q.offset() == 0));
    }

    /** Hands the fixed administrator to {@code @CurrentUser TntUserIdentity}. */
    static final class IdentityResolver implements org.springframework.web.reactive.result.method.HandlerMethodArgumentResolver {
        private final TntUserIdentity who;
        IdentityResolver(TntUserIdentity who) { this.who = who; }
        @Override public boolean supportsParameter(org.springframework.core.MethodParameter p) { return p.getParameterType() == TntUserIdentity.class; }
        @Override public Mono<Object> resolveArgument(org.springframework.core.MethodParameter p,
                org.springframework.web.reactive.BindingContext c, org.springframework.web.server.ServerWebExchange e) { return Mono.just(who); }
    }
}
