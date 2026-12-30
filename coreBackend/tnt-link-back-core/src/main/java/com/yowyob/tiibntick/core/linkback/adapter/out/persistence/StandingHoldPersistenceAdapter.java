package com.yowyob.tiibntick.core.linkback.adapter.out.persistence;

import com.yowyob.tiibntick.core.linkback.application.port.out.StandingHoldRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class StandingHoldPersistenceAdapter implements StandingHoldRepository {

    private final DatabaseClient db;

    @Override
    public Mono<Boolean> hold(UUID userId, String standing) {
        return db.sql("INSERT INTO tnt_link.person_standing_hold (user_id, standing, since) VALUES (:u, :s, now()) "
                        + "ON CONFLICT (user_id) DO NOTHING")
                .bind("u", userId).bind("s", standing).fetch().rowsUpdated()
                .flatMap(inserted -> inserted > 0 ? Mono.just(true)
                        // Already held: only the level of the sanction may change (suspended then banned).
                        : db.sql("UPDATE tnt_link.person_standing_hold SET standing = :s WHERE user_id = :u AND standing <> :s")
                                .bind("u", userId).bind("s", standing).fetch().rowsUpdated().thenReturn(false));
    }

    @Override
    public Mono<Boolean> release(UUID userId) {
        return db.sql("DELETE FROM tnt_link.person_standing_hold WHERE user_id = :u")
                .bind("u", userId).fetch().rowsUpdated().map(n -> n > 0);
    }

    @Override
    public Mono<Boolean> isHeld(UUID userId) {
        if (userId == null) {
            return Mono.just(false);
        }
        return db.sql("SELECT 1 AS held FROM tnt_link.person_standing_hold WHERE user_id = :u")
                .bind("u", userId).map((row, meta) -> true).one().defaultIfEmpty(false);
    }

    @Override
    public Flux<UUID> heldAmong(Collection<UUID> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Flux.empty();
        }
        return db.sql("SELECT user_id FROM tnt_link.person_standing_hold WHERE user_id IN (:ids)")
                .bind("ids", userIds).map((row, meta) -> row.get("user_id", UUID.class)).all();
    }
}
