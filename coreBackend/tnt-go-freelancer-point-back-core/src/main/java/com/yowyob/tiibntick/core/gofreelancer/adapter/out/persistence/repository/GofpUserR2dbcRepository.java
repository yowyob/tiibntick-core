package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Reactive R2DBC repository for GofpUser entity.
 */
public interface GofpUserR2dbcRepository extends ReactiveCrudRepository<GofpUser, UUID> {

    Mono<GofpUser> findByCoreUserId(UUID coreUserId);

    Mono<GofpUser> findByEmail(String email);

    /** Case- and space-insensitive (indexed by {@code idx_gofp_users_email_lower}); one account at most. */
    @org.springframework.data.r2dbc.repository.Query(
            "SELECT * FROM gofp_users WHERE lower(btrim(email)) = lower(btrim(:email)) LIMIT 1")
    Mono<GofpUser> findByEmailIgnoreCase(@org.springframework.data.repository.query.Param("email") String email);

    /** Same person whatever the way the number is written: the last nine digits of {@code phone} (indexed). */
    @org.springframework.data.r2dbc.repository.Query(
            "SELECT * FROM gofp_users WHERE right(regexp_replace(coalesce(phone, ''), '\\D', '', 'g'), 9) = :last9 "
                    + "AND length(regexp_replace(coalesce(phone, ''), '\\D', '', 'g')) >= 8 LIMIT 2")
    reactor.core.publisher.Flux<GofpUser> findByPhoneLast9(@org.springframework.data.repository.query.Param("last9") String last9);

    /** Every row in a fixed order (newest first, then the identifier): a window of it never overlaps the next. */
    @org.springframework.data.r2dbc.repository.Query("SELECT * FROM gofp_users ORDER BY created_at DESC NULLS LAST, id")
    reactor.core.publisher.Flux<GofpUser> findAllOrdered();
}
