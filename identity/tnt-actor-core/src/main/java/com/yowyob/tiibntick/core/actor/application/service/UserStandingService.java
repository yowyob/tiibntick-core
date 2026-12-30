package com.yowyob.tiibntick.core.actor.application.service;

import com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository;
import com.yowyob.tiibntick.core.actor.application.port.out.UserStandingListener;
import com.yowyob.tiibntick.core.actor.domain.exception.AccountStandingException;
import com.yowyob.tiibntick.core.actor.domain.exception.AccountStandingException.Kind;
import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import com.yowyob.tiibntick.core.auth.domain.model.AccountStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Sanctions and lifts on a person (D-257, D-260, D-262). A sanction belongs to the person, not to one of their profiles.
 * Every change is one conditional write that also appends the history line; two administrators acting at once cannot
 * overwrite each other (the loser gets a conflict and sees the new state).
 */
@Service
public class UserStandingService {

    private static final Logger log = LoggerFactory.getLogger(UserStandingService.class);
    static final int MIN_REASON = 3;
    static final int MAX_REASON = 500;

    private final ITntUserRepository users;
    private final List<UserStandingListener> listeners;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public UserStandingService(ITntUserRepository users, ObjectProvider<UserStandingListener> listeners) {
        this(users, listeners.orderedStream().toList(), Clock.systemUTC());
    }

    public UserStandingService(ITntUserRepository users, List<UserStandingListener> listeners, Clock clock) {
        this.users = users;
        this.listeners = listeners;
        this.clock = clock;
    }

    /** Restricts (read only), suspends (until a date) or bans the person. */
    public Mono<TntUser> sanction(UUID userId, AccountStatus to, String reason, Instant until, boolean immediate,
                                  UUID decidedBy) {
        if (to == null || to == AccountStatus.ACTIVE) {
            return Mono.error(new AccountStandingException(Kind.INVALID, "A sanction is RESTRICTED, SUSPENDED or BANNED"));
        }
        String cleanReason = cleanReason(reason);
        if (cleanReason == null) {
            return Mono.error(new AccountStandingException(Kind.INVALID,
                    "A reason of " + MIN_REASON + " to " + MAX_REASON + " characters is mandatory"));
        }
        if (to == AccountStatus.SUSPENDED && (until == null || !until.isAfter(clock.instant()))) {
            return Mono.error(new AccountStandingException(Kind.INVALID, "A suspension needs an end date in the future"));
        }
        if (to != AccountStatus.SUSPENDED && until != null) {
            return Mono.error(new AccountStandingException(Kind.INVALID, "Only a suspension has an end date"));
        }
        if (decidedBy != null && decidedBy.equals(userId)) {
            return Mono.error(new AccountStandingException(Kind.INVALID, "Nobody sanctions their own account"));
        }
        return apply(userId, to, cleanReason, to == AccountStatus.SUSPENDED ? until : null, immediate, decidedBy);
    }

    /** Puts the person back to ACTIVE, with a reason. */
    public Mono<TntUser> lift(UUID userId, String reason, UUID decidedBy) {
        String cleanReason = cleanReason(reason);
        if (cleanReason == null) {
            return Mono.error(new AccountStandingException(Kind.INVALID,
                    "A reason of " + MIN_REASON + " to " + MAX_REASON + " characters is mandatory"));
        }
        return apply(userId, AccountStatus.ACTIVE, cleanReason, null, false, decidedBy);
    }

    /** Records the end of every suspension whose date has passed (the gate already treats them as ACTIVE). */
    public Mono<Long> liftElapsedSuspensions(int batch) {
        return users.findElapsedSuspensions(clock.instant(), batch)
                .concatMap(u -> users.changeStatus(u.userId(), AccountStatus.ACTIVE, "Suspension ended", null, null, u.version())
                        .flatMap(after -> notifyListeners(u, after, AccountStatus.SUSPENDED, false).thenReturn(after))
                        .onErrorResume(e -> {
                            log.warn("Could not record the end of the suspension of {}: {}", u.userId(), e.getMessage());
                            return Mono.empty();
                        }))
                .count();
    }

    private Mono<TntUser> apply(UUID userId, AccountStatus to, String reason, Instant until, boolean immediate,
                                UUID decidedBy) {
        return users.findById(userId)
                .switchIfEmpty(Mono.error(new AccountStandingException(Kind.NOT_FOUND, "Unknown person " + userId)))
                .flatMap(before -> {
                    AccountStatus current = before.effectiveStatus(clock.instant());
                    if (to == AccountStatus.ACTIVE && current == AccountStatus.ACTIVE) {
                        return Mono.error(new AccountStandingException(Kind.CONFLICT, "The account is not sanctioned"));
                    }
                    if (to != AccountStatus.ACTIVE && current == to && sameEnd(before.statusUntil(), until)) {
                        return Mono.error(new AccountStandingException(Kind.CONFLICT, "The account is already " + to));
                    }
                    return beforeChange(before, current, to, reason, until, immediate, decidedBy)
                            .then(Mono.defer(() -> users.changeStatus(userId, to, reason, until, decidedBy, before.version())))
                            .switchIfEmpty(Mono.error(new AccountStandingException(Kind.CONFLICT,
                                    "The account was changed by someone else; reload it")))
                            .flatMap(after -> notifyListeners(before, after, current, immediate).thenReturn(after));
                });
    }

    /** The listeners that must act before the change (the journal line): their failure refuses the change (D-378). */
    private Mono<Void> beforeChange(TntUser before, AccountStatus previous, AccountStatus to, String reason,
                                    Instant until, boolean immediate, UUID decidedBy) {
        return Flux.fromIterable(listeners)
                .concatMap(l -> l.beforeStandingChange(before, previous, to, reason, until, immediate, decidedBy))
                .then();
    }

    private Mono<Void> notifyListeners(TntUser before, TntUser after, AccountStatus previous, boolean immediate) {
        return Flux.fromIterable(listeners)
                .concatMap(l -> l.onStandingChanged(before, after, previous, immediate)
                        .onErrorResume(e -> {
                            log.warn("Standing listener {} failed for {}: {}", l.getClass().getSimpleName(),
                                    after.userId(), e.getMessage());
                            return Mono.empty();
                        }))
                .then();
    }

    private static boolean sameEnd(Instant a, Instant b) {
        return a == null ? b == null : a.equals(b);
    }

    private static String cleanReason(String reason) {
        if (reason == null) {
            return null;
        }
        String t = reason.strip();
        return t.length() < MIN_REASON || t.length() > MAX_REASON ? null : t;
    }
}
