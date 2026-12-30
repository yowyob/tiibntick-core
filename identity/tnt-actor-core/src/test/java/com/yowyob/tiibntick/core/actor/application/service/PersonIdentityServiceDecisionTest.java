package com.yowyob.tiibntick.core.actor.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository;
import com.yowyob.tiibntick.core.actor.domain.exception.AccountStandingException;
import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import com.yowyob.tiibntick.core.auth.domain.model.AccountStatus;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/** D-364 (the reviewer differs from the person) and D-378 (the decision is journaled first, or refused with a 503). */
@DisplayName("D-364 / D-378 — identity decision of a person")
class PersonIdentityServiceDecisionTest {

    private final ITntUserRepository users = mock(ITntUserRepository.class);
    private final IAdminActionRecorder recorder = mock(IAdminActionRecorder.class);
    private final PersonIdentityService service = new PersonIdentityService(users);
    private final UUID person = UUID.randomUUID();
    private final UUID officer = UUID.randomUUID();

    PersonIdentityServiceDecisionTest() {
        service.setJournal(new StaticListableBeanFactory(Map.of("r", recorder)).getBeanProvider(IAdminActionRecorder.class));
    }

    private TntUser row(String identity) {
        Instant now = Instant.now();
        return new TntUser(person, now, UUID.randomUUID(), null, now, null, AccountStatus.ACTIVE, null, now, null, null,
                identity, null, null, null, null, null, 1);
    }

    @Test
    @DisplayName("nobody decides on their own identity, whatever the route")
    void aPersonCannotDecideOnThemselves() {
        StepVerifier.create(service.decide(person, "VERIFIED", null, person))
                .expectErrorSatisfies(e -> assertThat(((AccountStandingException) e).kind())
                        .isEqualTo(AccountStandingException.Kind.INVALID))
                .verify();
        StepVerifier.create(service.onProfileDecided(person, "VERIFIED", person, null))
                .expectError(AccountStandingException.class).verify();
        verify(users, never()).changeIdentity(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("the journal line is written before the change; when it cannot be, the identity is not touched (503)")
    void journalFailureRefusesTheDecision() {
        when(users.findById(person)).thenReturn(Mono.just(row("PENDING")));
        when(recorder.recordRequired(any())).thenReturn(Mono.error(
                new IAdminActionRecorder.JournalUnavailableException(new IllegalStateException("db down"))));

        StepVerifier.create(service.decide(person, "VERIFIED", null, officer))
                .expectError(IAdminActionRecorder.JournalUnavailableException.class).verify();
        verify(users, never()).changeIdentity(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("with a working journal the decision is journaled once, then applied")
    void journaledThenApplied() {
        when(users.findById(person)).thenReturn(Mono.just(row("PENDING")));
        when(recorder.recordRequired(any())).thenReturn(Mono.empty());
        when(users.changeIdentity(any(), any(), any(), any(), any())).thenReturn(Mono.just(row("VERIFIED")));

        StepVerifier.create(service.decide(person, "VERIFIED", null, officer)).expectNextCount(1).verifyComplete();
        verify(recorder).recordRequired(any());
        verify(users).changeIdentity(person, "VERIFIED", Set.of("PENDING", "UNDER_REVIEW", "VERIFIED", "REJECTED"), officer, null);
    }
}
