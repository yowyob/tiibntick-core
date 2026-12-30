package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.auth.application.port.out.IHandoverCodePolicy;
import com.yowyob.tiibntick.core.auth.domain.model.HandoverCodeRules;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IHandoverAttemptJournal;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IHandoverAttemptStore;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.HandoverCodeBlockedException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.HandoverStep;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import java.util.Optional;

/**
 * The single place where a handover code typed by a courier or a recipient is checked (D-269). On top of the hash
 * comparison it counts the wrong codes per delivery and step: {@code maxAttempts} in a row block the step for
 * {@code blockMinutes} (the right code is refused too while it lasts), and an administrator is told when the cumulative
 * count reaches {@code alertThreshold}. Failures are journaled by their count only: <b>the code is never logged nor
 * stored</b>. Every check (right, wrong or refused because blocked) is also appended to the immutable journal
 * ({@link IHandoverAttemptJournal}, D-318): who, when, which step, what came out. The limits are the administrator's ({@link IHandoverCodePolicy}); defaults 5 / 15 min / 10.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HandoverCodeVerifier {

    private final IHandoverAttemptStore attempts;
    private final OtpService otpService;

    private IHandoverCodePolicy policy;
    private IHandoverAttemptJournal journal;

    @Autowired(required = false)
    void setJournal(IHandoverAttemptJournal journal) {
        this.journal = journal;
    }

    @Autowired(required = false)
    void setPolicy(IHandoverCodePolicy policy) {
        this.policy = policy;
    }

    /**
     * {@code true} when {@code code} matches {@code hash}; {@code false} when it does not (the wrong code is counted).
     * Errors with 429 {@code HANDOVER_CODE_BLOCKED} when the step is blocked. A blank code is the caller's business
     * (a missing code is not a guess and counts nothing).
     */
    public Mono<Boolean> verify(UUID tenantId, UUID deliveryId, HandoverStep step, String code, String hash) {
        return attempts.blockedUntil(deliveryId, step)
                // audit 2026-12-25 (GOFPM-012): fail closed. When the counter cannot be read, the code is not checked at
                // all: checking it "without a block" gave an unlimited number of guesses over a space of a million codes
                // to whoever could make the counter store fail.
                .onErrorMap(e -> {
                    log.error("HANDOVER_ATTEMPTS_UNREADABLE delivery={} step={} — verification refused", deliveryId, step, e);
                    return new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                            "The code check is temporarily unavailable, try again in a moment");
                })
                .flatMap(until -> note(tenantId, deliveryId, step, IHandoverAttemptJournal.Outcome.BLOCKED)
                        .then(Mono.<Boolean>error(new HandoverCodeBlockedException(
                                Math.max(1, Duration.between(Instant.now(), until).toSeconds())))))
                .switchIfEmpty(Mono.defer(() -> check(tenantId, deliveryId, step, code, hash)));
    }

    private Mono<Boolean> check(UUID tenantId, UUID deliveryId, HandoverStep step, String code, String hash) {
        // BCrypt on a worker thread, not on the event loop (audit 2026-12-25, GOFP-013)
        Mono<Boolean> verified = code != null && !code.isBlank() && hash != null
                ? Mono.fromCallable(() -> otpService.verifyOtp(code, hash)).subscribeOn(reactor.core.scheduler.Schedulers.boundedElastic())
                : Mono.just(Boolean.FALSE);
        return verified.flatMap(matches -> afterVerification(tenantId, deliveryId, step, code, matches));
    }

    private Mono<Boolean> afterVerification(UUID tenantId, UUID deliveryId, HandoverStep step, String code, boolean matches) {
        if (matches) {
            return attempts.recordSuccess(deliveryId, step)
                    .onErrorResume(e -> {
                        log.warn("HANDOVER_ATTEMPTS_NOT_RESET delivery={} step={}", deliveryId, step, e);
                        return Mono.empty();
                    })
                    .then(note(tenantId, deliveryId, step, IHandoverAttemptJournal.Outcome.OK))
                    .thenReturn(Boolean.TRUE);
        }
        if (code == null || code.isBlank()) {
            return Mono.just(Boolean.FALSE);
        }
        return rules(tenantId)
                .flatMap(r -> attempts.recordFailure(deliveryId, step, r.maxAttempts(), r.blockDuration(), r.alertThreshold()))
                .doOnNext(f -> {
                    log.warn("HANDOVER_CODE_WRONG delivery={} step={} inARow={} total={}{}", deliveryId, step, f.failures(),
                            f.cumulative(), f.blockedUntil() != null && f.blockedUntil().isAfter(Instant.now())
                                    ? " blockedUntil=" + f.blockedUntil() : "");
                    if (f.alertRaised()) {
                        log.error("HANDOVER_CODE_SUSPICION delivery={} step={} total={} — left to the administrator "
                                + "(admin spec: handover supervision)", deliveryId, step, f.cumulative());
                    }
                })
                .onErrorResume(e -> {
                    log.error("HANDOVER_CODE_WRONG_NOT_COUNTED delivery={} step={}", deliveryId, step, e);
                    return Mono.empty();
                })
                .then(note(tenantId, deliveryId, step, IHandoverAttemptJournal.Outcome.WRONG_CODE))
                .thenReturn(Boolean.FALSE);
    }

    /**
     * Appends one line to the journal (D-318): the person who typed (the {@code sub} of the caller, empty when not
     * identified), never the code. Best effort: a journal failure is logged and never changes the outcome of the check.
     */
    private Mono<Void> note(UUID tenantId, UUID deliveryId, HandoverStep step, IHandoverAttemptJournal.Outcome outcome) {
        if (journal == null) {
            return Mono.empty();
        }
        return ReactiveSecurityContextHolder.getContext()
                .map(c -> c.getAuthentication() == null ? "" : String.valueOf(c.getAuthentication().getName()))
                .map(HandoverCodeVerifier::uuidOrNull)
                .defaultIfEmpty(Optional.empty())
                .flatMap(actor -> journal.append(deliveryId, tenantId, step, outcome, actor.orElse(null)))
                .onErrorResume(e -> {
                    log.error("HANDOVER_JOURNAL_NOT_WRITTEN delivery={} step={} outcome={}", deliveryId, step, outcome, e);
                    return Mono.empty();
                });
    }

    private static Optional<UUID> uuidOrNull(String name) {
        try {
            return Optional.of(UUID.fromString(name));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private Mono<HandoverCodeRules> rules(UUID tenantId) {
        if (policy == null) {
            return Mono.just(HandoverCodeRules.defaults());
        }
        return policy.rulesOf(tenantId).defaultIfEmpty(HandoverCodeRules.defaults())
                .onErrorReturn(HandoverCodeRules.defaults());
    }
}
