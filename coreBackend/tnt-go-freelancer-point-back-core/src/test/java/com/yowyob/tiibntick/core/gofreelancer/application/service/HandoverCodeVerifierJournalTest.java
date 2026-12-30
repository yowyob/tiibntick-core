package com.yowyob.tiibntick.core.gofreelancer.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IHandoverAttemptJournal;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IHandoverAttemptJournal.Outcome;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IHandoverAttemptStore;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.HandoverCodeBlockedException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.HandoverStep;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import reactor.core.publisher.Mono;

/** Every check of a handover code leaves one line in the immutable journal (D-318): who, step, outcome, never the code. */
@DisplayName("Handover code verifier — attempt journal")
class HandoverCodeVerifierJournalTest {

    private final UUID tenant = UUID.randomUUID(), delivery = UUID.randomUUID(), actor = UUID.randomUUID();
    private final IHandoverAttemptStore attempts = mock(IHandoverAttemptStore.class);
    private final IHandoverAttemptJournal journal = mock(IHandoverAttemptJournal.class);
    private final OtpService otp = new OtpService();
    private HandoverCodeVerifier verifier;
    private String hash;

    @BeforeEach
    void setUp() {
        verifier = new HandoverCodeVerifier(attempts, otp);
        verifier.setJournal(journal);
        hash = otp.hashOtp("123456");
        when(attempts.blockedUntil(any(), any())).thenReturn(Mono.empty());
        when(attempts.recordSuccess(any(), any())).thenReturn(Mono.empty());
        when(attempts.recordFailure(any(), any(), anyInt(), any(), anyInt()))
                .thenReturn(Mono.just(new IHandoverAttemptStore.Failure(1, 1, null, false)));
        when(journal.append(any(), any(), any(), any(), any())).thenReturn(Mono.empty());
    }

    private <T> Mono<T> asCaller(Mono<T> m) {
        return m.contextWrite(ReactiveSecurityContextHolder.withSecurityContext(Mono.just(new SecurityContextImpl(
                new UsernamePasswordAuthenticationToken(actor.toString(), "n/a", List.of())))));
    }

    @Test
    @DisplayName("a right code is journaled OK, with the person who typed it")
    void rightCodeIsOk() {
        assertThat(asCaller(verifier.verify(tenant, delivery, HandoverStep.RELAY_DEPOSIT, "123456", hash)).block()).isTrue();

        verify(journal).append(delivery, tenant, HandoverStep.RELAY_DEPOSIT, Outcome.OK, actor);
    }

    @Test
    @DisplayName("a wrong code is journaled WRONG_CODE; the journal receives no code, only ids and the outcome")
    void wrongCodeIsJournaled() {
        assertThat(asCaller(verifier.verify(tenant, delivery, HandoverStep.PICKUP, "000000", hash)).block()).isFalse();

        verify(journal).append(delivery, tenant, HandoverStep.PICKUP, Outcome.WRONG_CODE, actor);
    }

    @Test
    @DisplayName("a step that is blocked is journaled BLOCKED and still answers 429")
    void blockedStepIsJournaled() {
        when(attempts.blockedUntil(delivery, HandoverStep.DELIVERY)).thenReturn(Mono.just(Instant.now().plus(Duration.ofMinutes(5))));

        assertThatThrownBy(() -> asCaller(verifier.verify(tenant, delivery, HandoverStep.DELIVERY, "123456", hash)).block())
                .isInstanceOf(HandoverCodeBlockedException.class);

        verify(journal).append(delivery, tenant, HandoverStep.DELIVERY, Outcome.BLOCKED, actor);
    }

    @Test
    @DisplayName("GOFPM-012: when the attempt counter cannot be read the check fails closed (503), even for a right code")
    void unreadableCounterFailsClosed() {
        when(attempts.blockedUntil(any(), any())).thenReturn(Mono.error(new IllegalStateException("redis down")));

        assertThatThrownBy(() -> verifier.verify(tenant, delivery, HandoverStep.DELIVERY, "123456", hash).block())
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class)
                .satisfies(e -> assertThat(((org.springframework.web.server.ResponseStatusException) e).getStatusCode().value()).isEqualTo(503));
        verify(attempts, never()).recordSuccess(any(), any());
        verify(attempts, never()).recordFailure(any(), any(), anyInt(), any(), anyInt());
    }

    @Test
    @DisplayName("a missing code is not a guess: nothing is journaled")
    void missingCodeIsNotJournaled() {
        assertThat(verifier.verify(tenant, delivery, HandoverStep.PICKUP, " ", hash).block()).isFalse();

        verify(journal, never()).append(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("an unidentified caller is journaled without a person; a journal failure never changes the outcome")
    void anonymousAndFailingJournal() {
        when(journal.append(any(), any(), any(), any(), any())).thenReturn(Mono.error(new IllegalStateException("db down")));

        assertThat(verifier.verify(tenant, delivery, HandoverStep.RELAY_EXIT, "123456", hash).block()).isTrue();
        assertThat(verifier.verify(tenant, delivery, HandoverStep.RELAY_EXIT, "000000", hash).block()).isFalse();

        verify(journal).append(eq(delivery), eq(tenant), eq(HandoverStep.RELAY_EXIT), eq(Outcome.OK), eq(null));
        verify(journal).append(eq(delivery), eq(tenant), eq(HandoverStep.RELAY_EXIT), eq(Outcome.WRONG_CODE), eq(null));
    }
}
