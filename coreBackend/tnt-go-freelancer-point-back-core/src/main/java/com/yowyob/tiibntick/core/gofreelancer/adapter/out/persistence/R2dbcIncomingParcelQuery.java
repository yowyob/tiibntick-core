package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IncomingParcelQueryPort;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * {@link IncomingParcelQueryPort} on {@code delivery_needs} joined to {@code deliveries} (changeset {@code la1ter-001}).
 * Served by {@code idx_delivery_needs_recipient_email} and {@code idx_deliveries_delivery_need_id}; the expression of
 * the match is the one of the index.
 */
@Component
@RequiredArgsConstructor
public class R2dbcIncomingParcelQuery implements IncomingParcelQueryPort {

    private final DatabaseClient db;

    @Override
    public Flux<Row> findSentTo(UUID callerUserId, String email, String phone, int limit, long offset) {
        String last9 = com.yowyob.tiibntick.core.gofreelancer.domain.policy.RecipientContacts.last9(phone);
        boolean byEmail = email != null && !email.isBlank();
        java.util.List<String> any = new java.util.ArrayList<>();
        if (callerUserId != null) {
            any.add("n.recipient_user_id = :caller");
        }
        if (byEmail) {
            any.add("(COALESCE(n.recipient_mode, 'EXTERNAL') = 'EXTERNAL' AND n.recipient_email IS NOT NULL "
                    + "AND lower(btrim(n.recipient_email)) = lower(btrim(:email)))");
        }
        if (last9 != null) {
            any.add("(COALESCE(n.recipient_mode, 'EXTERNAL') = 'EXTERNAL' AND n.recipient_phone IS NOT NULL "
                    + "AND length(regexp_replace(n.recipient_phone, '\\D', '', 'g')) >= 8 "
                    + "AND right(regexp_replace(n.recipient_phone, '\\D', '', 'g'), 9) = :last9)");
        }
        if (any.isEmpty()) {
            return Flux.empty();
        }
        String sql = "SELECT n.id AS need_id, d.id AS delivery_id, n.user_id, n.title, n.delivery_address_id, "
                + "n.target_relay_point_id, n.sender_first_name, n.sender_last_name, n.created_at "
                + "FROM delivery_needs n JOIN deliveries d ON d.delivery_need_id = n.id "
                + "WHERE (" + String.join(" OR ", any) + ")"
                + (callerUserId != null ? " AND n.user_id <> :caller" : "")
                + " ORDER BY n.created_at DESC NULLS LAST, n.id DESC LIMIT :limit OFFSET :offset";
        org.springframework.r2dbc.core.DatabaseClient.GenericExecuteSpec spec = db.sql(sql)
                .bind("limit", limit).bind("offset", offset);
        if (callerUserId != null) {
            spec = spec.bind("caller", callerUserId);
        }
        if (byEmail) {
            spec = spec.bind("email", email);
        }
        if (last9 != null) {
            spec = spec.bind("last9", last9);
        }
        return spec
                .map((row, meta) -> new Row(row.get("need_id", UUID.class), row.get("delivery_id", UUID.class),
                        row.get("user_id", UUID.class), row.get("title", String.class),
                        row.get("delivery_address_id", UUID.class), row.get("target_relay_point_id", UUID.class),
                        row.get("sender_first_name", String.class), row.get("sender_last_name", String.class),
                        instant(row.get("created_at", LocalDateTime.class))))
                .all();
    }

    private static java.time.Instant instant(LocalDateTime t) {
        return t == null ? null : t.toInstant(ZoneOffset.UTC);
    }
}
