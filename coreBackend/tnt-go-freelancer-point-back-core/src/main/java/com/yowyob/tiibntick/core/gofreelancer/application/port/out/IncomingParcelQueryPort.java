package com.yowyob.tiibntick.core.gofreelancer.application.port.out;

import java.time.Instant;
import java.util.UUID;
import reactor.core.publisher.Flux;

/**
 * Read-only query of the delivery needs sent to an e-mail address that already have a delivery (LA-1ter, D-310).
 * The need holds the e-mail typed for the recipient; the match ignores case and surrounding spaces.
 */
public interface IncomingParcelQueryPort {

    /** What the need and its delivery hold; the delivery state comes from the core afterwards. */
    record Row(UUID needId, UUID deliveryId, UUID ownerUserId, String title, UUID deliveryAddressId,
               UUID targetRelayPointId, String senderFirstName, String senderLastName, Instant createdAt) { }

    /** Newest first (creation date, then id), {@code limit} rows from {@code offset}. */
    default Flux<Row> findSentTo(String email, int limit, long offset) {
        return findSentTo(null, email, null, limit, offset);
    }

    /**
     * The parcels sent to a person (D-314): those whose chosen account is {@code callerUserId}, and those typed with
     * their e-mail or phone (modes EXTERNAL and older needs only; the sender-held modes are never listed), never the
     * ones the caller sent himself. Any argument may be {@code null}.
     */
    Flux<Row> findSentTo(java.util.UUID callerUserId, String email, String phone, int limit, long offset);
}
