package com.yowyob.tiibntick.core.actor.application.service;

import com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository;
import com.yowyob.tiibntick.core.actor.domain.exception.AccountStandingException;
import com.yowyob.tiibntick.core.actor.domain.exception.AccountStandingException.Kind;
import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * Identity verification of the PERSON (D-262 Q19): one verification serves every profile. The profile-level KYC flow
 * (submit, validate) stays as it is and feeds this service, so the badge and the rules that ask for a verified identity
 * read one value. Failing to mirror never fails the profile KYC.
 */
@Service
public class PersonIdentityService implements com.yowyob.tiibntick.core.auth.application.port.in.IPersonIdentity {

    private static final Logger log = LoggerFactory.getLogger(PersonIdentityService.class);

    private final ITntUserRepository users;
    private org.springframework.beans.factory.ObjectProvider<com.yowyob.tiibntick.common.audit.IAdminActionRecorder> journal;

    public PersonIdentityService(ITntUserRepository users) {
        this.users = users;
    }

    private org.springframework.beans.factory.ObjectProvider<com.yowyob.tiibntick.core.actor.application.port.out.IUserEventPublisher> events;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setEvents(org.springframework.beans.factory.ObjectProvider<com.yowyob.tiibntick.core.actor.application.port.out.IUserEventPublisher> events) {
        this.events = events;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setJournal(org.springframework.beans.factory.ObjectProvider<com.yowyob.tiibntick.common.audit.IAdminActionRecorder> journal) {
        this.journal = journal;
    }


    /** Whether the identity of the person is verified (D-364): the profile files read it instead of keeping a state. */
    @Override
    public Mono<Boolean> isVerified(UUID userId) {
        return users.findById(userId).map(u -> "VERIFIED".equals(u.identityKycStatus())).defaultIfEmpty(false);
    }

    /** A profile submitted documents: the person goes under review unless already verified. */
    @Override
    public Mono<Void> onSubmitted(UUID userId) {
        return users.changeIdentity(userId, "UNDER_REVIEW", Set.of("PENDING", "REJECTED"), null, null)
                .flatMap(after -> announce(after, null, null).thenReturn(after))
                .then()
                .onErrorResume(e -> mirrorFailed(userId, e));
    }

    /** A profile was approved or rejected by a reviewer. A verified person is never un-verified by a profile rejection. */
    @Override
    public Mono<Void> onProfileDecided(UUID userId, String status, UUID reviewer, String rejection) {
        if (reviewer != null && reviewer.equals(userId)) {
            // D-364: the one who decides is never the person decided on, whatever the profile
            return Mono.error(new AccountStandingException(Kind.INVALID, "Nobody decides on their own identity"));
        }
        Mono<TntUser> change = (switch (status) {
            case "VERIFIED" -> users.changeIdentity(userId, "VERIFIED", Set.of("PENDING", "UNDER_REVIEW", "REJECTED"), reviewer, null);
            case "REJECTED" -> users.changeIdentity(userId, "REJECTED", Set.of("PENDING", "UNDER_REVIEW"), reviewer, rejection);
            default -> Mono.<TntUser>empty();
        }).flatMap(after -> announce(after, null, reviewer).thenReturn(after));
        return change.then().onErrorResume(e -> mirrorFailed(userId, e));
    }

    /**
     * The administrator's own decision on the person: approve, reject (reason mandatory) or send back to PENDING (also
     * the way to withdraw a verification). Any current value may be replaced.
     */
    public Mono<TntUser> decide(UUID userId, String decision, String reason, UUID reviewer) {
        String to = decision == null ? "" : decision.strip().toUpperCase();
        if (!Set.of("VERIFIED", "REJECTED", "PENDING").contains(to)) {
            return Mono.error(new AccountStandingException(Kind.INVALID, "decision must be VERIFIED, REJECTED or PENDING"));
        }
        if (reviewer != null && reviewer.equals(userId)) {
            return Mono.error(new AccountStandingException(Kind.INVALID, "Nobody decides on their own identity"));
        }
        String clean = reason == null ? null : reason.strip();
        if (!to.equals("VERIFIED") && (clean == null || clean.length() < 3 || clean.length() > 500)) {
            return Mono.error(new AccountStandingException(Kind.INVALID, "A reason of 3 to 500 characters is mandatory"));
        }
        return users.findById(userId)
                .switchIfEmpty(Mono.error(new AccountStandingException(Kind.NOT_FOUND, "Unknown person " + userId)))
                .flatMap(u -> {
                    if (to.equals(u.identityKycStatus())) {
                        return Mono.error(new AccountStandingException(Kind.CONFLICT, "The identity is already " + to));
                    }
                    Set<String> from = Set.of("PENDING", "UNDER_REVIEW", "VERIFIED", "REJECTED");
                    // D-378: the line comes first and is required; when the journal cannot be written nothing changes (503)
                    return recordRequired(u, to, reviewer, clean)
                            .then(Mono.defer(() -> users.changeIdentity(userId, to, from, reviewer,
                                    to.equals("REJECTED") ? clean : null)))
                            .switchIfEmpty(Mono.error(new AccountStandingException(Kind.CONFLICT, "The identity was changed by someone else")))
                            .flatMap(after -> announce(after, u.identityKycStatus(), reviewer).thenReturn(after));
                });
    }

    private Mono<Void> announce(TntUser after, String from, UUID reviewer) {
        var publisher = events == null ? null : events.getIfAvailable();
        if (publisher == null) {
            return Mono.empty();
        }
        return publisher.publishIdentityChanged(new com.yowyob.tiibntick.core.actor.domain.event.UserIdentityChangedEvent(
                        UUID.randomUUID(), after.userId(), after.firstSeenTenantId(), from, after.identityKycStatus(),
                        reviewer, java.time.Instant.now()))
                .onErrorResume(e -> {
                    log.warn("Identity event of {} not published: {}", after.userId(), e.getMessage());
                    return Mono.empty();
                });
    }

    private Mono<Void> recordRequired(TntUser before, String to, UUID reviewer, String reason) {
        var recorder = journal == null ? null : journal.getIfAvailable();
        if (recorder == null || reviewer == null) {
            return Mono.empty();
        }
        return recorder.recordRequired(new com.yowyob.tiibntick.common.audit.IAdminActionRecorder.AdminAction(reviewer,
                "USER_IDENTITY_DECISION", "USER", before.userId().toString(), before.firstSeenTenantId(), reason,
                java.util.Map.of("from", String.valueOf(before.identityKycStatus()), "to", to)));
    }

    private Mono<Void> mirrorFailed(UUID userId, Throwable e) {
        log.warn("Identity of person {} could not be mirrored on the registry: {}", userId, e.getMessage());
        return Mono.empty();
    }
}
