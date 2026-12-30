package com.yowyob.tiibntick.core.gofreelancer.application.port.in;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import reactor.core.publisher.Mono;

/**
 * The parcels sent to the caller (LA-1ter, D-310): the deliveries whose recipient is the caller's account, found by the
 * e-mail the sender typed for the recipient. Read only. It never carries a code, a phone number or an e-mail address.
 */
public interface IncomingParcelsUseCase {

    int DEFAULT_SIZE = 20;
    int MAX_SIZE = 50;

    /** Where the parcel is going: the relay point chosen by the sender, else the delivery address (text only). */
    record Arrival(String type, UUID relayPointId, String label) {
        public static final String RELAY_POINT = "RELAY_POINT";
        public static final String ADDRESS = "ADDRESS";
    }

    /**
     * One parcel. {@code deliveryId} is the id of the parcel chat (context {@code PARCEL}); {@code state} is the simplified
     * state ({@link #STATES}); {@code deliveryCode} says whether the recipient still has to wait for a code
     * ({@code TO_EXPECT}), has used it ({@code USED}) or will not need it ({@code NOT_NEEDED}), and is never the code.
     */
    record IncomingParcel(UUID deliveryId, UUID needId, String state, String title, String trackingCode, Arrival arrival,
                          Instant expectedAt, String ownerName, String deliveryCode) { }

    /** One page, newest first; {@code hasMore} says whether another page follows. */
    record IncomingPage(List<IncomingParcel> items, int page, int size, boolean hasMore) { }

    List<String> STATES = List.of("PREPARING", "ON_THE_WAY", "AT_RELAY", "DELIVERED", "ON_HOLD", "FAILED", "CANCELLED");
    String TO_EXPECT = "TO_EXPECT";
    String USED = "USED";
    String NOT_NEEDED = "NOT_NEEDED";

    /**
     * @param callerUserId the person (JWT {@code sub})
     * @param tenantId     the caller's space; a delivery the core does not hold in this space is never listed
     * @param page         from 0; out-of-range values are brought back to the bounds
     * @param size         1 to {@value #MAX_SIZE}, {@value #DEFAULT_SIZE} when not positive
     */
    Mono<IncomingPage> incoming(UUID callerUserId, UUID tenantId, int page, int size);
}
