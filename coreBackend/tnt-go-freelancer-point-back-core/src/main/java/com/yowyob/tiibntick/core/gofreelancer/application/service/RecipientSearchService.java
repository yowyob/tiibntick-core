package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.policy.RecipientContacts;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * Finds the TiiBnTick account a sender wants to send a parcel to, by the exact e-mail or phone he knows (D-314). It
 * answers with a short name only (never a phone, an e-mail or a profile), a few lookups a minute per person, so it
 * cannot be used to list the people of the platform.
 */
@Service
@RequiredArgsConstructor
public class RecipientSearchService {

    public static final String TOO_MANY = "RECIPIENT_SEARCH_RATE_LIMITED";
    public static final String QUERY_REQUIRED = "RECIPIENT_SEARCH_QUERY_REQUIRED";

    /** Lookups allowed per person per minute. */
    static final int PER_MINUTE = 10;

    /** {@code found=false} also covers a query that matches the caller himself ({@code you=true}). */
    public record Match(boolean found, boolean you, UUID userId, String displayName) { }

    private final GofpUserRepository users;
    private final ConcurrentHashMap<UUID, ConcurrentLinkedDeque<Long>> recent = new ConcurrentHashMap<>();

    public Mono<Match> search(UUID callerUserId, String email, String phone) {
        String mail = RecipientContacts.email(email);
        String last9 = RecipientContacts.last9(phone);
        if (mail == null && last9 == null) {
            return Mono.error(new CodedStatusException(HttpStatus.BAD_REQUEST, QUERY_REQUIRED,
                    "Indiquez l'adresse e-mail ou le numéro de téléphone exact du destinataire"));
        }
        if (!allow(callerUserId)) {
            return Mono.error(new CodedStatusException(HttpStatus.TOO_MANY_REQUESTS, TOO_MANY,
                    "Trop de recherches, réessayez dans une minute"));
        }
        Mono<com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser> byMail =
                mail == null ? Mono.empty() : users.findByEmailIgnoreCase(mail);
        return byMail.switchIfEmpty(Mono.defer(() -> last9 == null ? Mono.empty() : users.findByPhoneLast9(last9)))
                .map(u -> callerUserId != null && callerUserId.equals(u.getCoreUserId())
                        ? new Match(false, true, null, null)
                        : new Match(u.getCoreUserId() != null, false, u.getCoreUserId(),
                                RecipientContacts.shortName(u.getFirstName(), u.getLastName())))
                .defaultIfEmpty(new Match(false, false, null, null));
    }

    private boolean allow(UUID caller) {
        if (caller == null) {
            return false;
        }
        long now = System.currentTimeMillis();
        long since = now - Duration.ofMinutes(1).toMillis();
        ConcurrentLinkedDeque<Long> window = recent.computeIfAbsent(caller, k -> new ConcurrentLinkedDeque<>());
        synchronized (window) {
            while (!window.isEmpty() && window.peekFirst() < since) {
                window.pollFirst();
            }
            if (window.size() >= PER_MINUTE) {
                return false;
            }
            window.addLast(now);
            return true;
        }
    }
}
