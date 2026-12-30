package com.yowyob.tiibntick.core.gofreelancer.application.port.out;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Outbound port for GofpUser persistence operations.
 */
public interface GofpUserRepository {

    Mono<GofpUser> save(GofpUser user);

    Mono<GofpUser> findById(UUID id);

    Mono<GofpUser> findByCoreUserId(UUID coreUserId);

    Mono<GofpUser> findByEmail(String email);

    /**
     * The account whose e-mail is this one, ignoring case and surrounding spaces ("Marie@X.org " finds "marie@x.org").
     * The default falls back on the exact and lower-case lookups for the implementations that predate it.
     */
    default Mono<GofpUser> findByEmailIgnoreCase(String email) {
        if (email == null || email.isBlank()) {
            return Mono.empty();
        }
        String typed = email.strip();
        return findByEmail(typed).switchIfEmpty(Mono.defer(() -> findByEmail(typed.toLowerCase(java.util.Locale.ROOT))));
    }

    /** The account whose phone ends with these nine digits (national and international forms of one number). */
    default Mono<GofpUser> findByPhoneLast9(String last9) {
        return Mono.empty();
    }

    /** The account holding this phone number, however it is written; {@code null}-safe. */
    default Mono<GofpUser> findByPhone(String phone) {
        String last9 = com.yowyob.tiibntick.core.gofreelancer.domain.policy.RecipientContacts.last9(phone);
        return last9 == null ? Mono.empty() : findByPhoneLast9(last9);
    }

    Flux<GofpUser> findAll();

    Mono<Void> deleteById(UUID id);
}
