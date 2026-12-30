package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.CourierSearchStore;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.UUID;

/** {@link CourierSearchStore} over {@code gofp_freelancers} joined to {@code gofp_users}. */
@Component
@RequiredArgsConstructor
public class R2dbcCourierSearchStore implements CourierSearchStore {

    private static final String SELECT = "SELECT f.core_user_id AS user_id, u.first_name, u.last_name, "
            + "u.profile_photo_url, f.availability_status FROM gofp_freelancers f "
            + "JOIN gofp_users u ON u.core_user_id = f.core_user_id "
            + "WHERE f.status = 'APPROVED' AND f.is_active = TRUE AND u.is_active = TRUE ";

    private final DatabaseClient db;

    @Override
    public Flux<Found> byName(String name, int limit) {
        String like = "%" + name.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return db.sql(SELECT + "AND (u.first_name ILIKE :q OR u.last_name ILIKE :q OR (u.first_name || ' ' || u.last_name) ILIKE :q) "
                        + "ORDER BY u.first_name, u.last_name, f.core_user_id LIMIT :l")
                .bind("q", like).bind("l", limit).map((r, m) -> found(r)).all();
    }

    @Override
    public Flux<Found> byPhoneDigits(String digits, int limit) {
        // GOFP-027: the first predicate is the expression of idx_gofp_users_phone_last9 (last 9 digits), so the
        // index narrows the scan; the second keeps the exact full-number match.
        return db.sql(SELECT + "AND right(regexp_replace(coalesce(u.phone, ''), '\\D', '', 'g'), 9) = right(:d, 9) "
                        + "AND regexp_replace(coalesce(u.phone, ''), '\\D', '', 'g') = :d "
                        + "ORDER BY f.core_user_id LIMIT :l")
                .bind("d", digits).bind("l", limit).map((r, m) -> found(r)).all();
    }

    private static Found found(io.r2dbc.spi.Readable r) {
        String last = r.get("last_name", String.class);
        String name = r.get("first_name", String.class) + (last == null || last.isBlank() ? "" : " " + last.charAt(0) + ".");
        return new Found(r.get("user_id", UUID.class), name, r.get("profile_photo_url", String.class),
                r.get("availability_status", String.class));
    }
}
