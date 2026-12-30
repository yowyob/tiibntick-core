package com.yowyob.tiibntick.core.gofreelancer.application.port.in;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayDeposit;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayDepositStorage;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Inbound port for relay deposit operations.
 */
public interface RelayDepositUseCase {

    /**
     * Creates a new RelayDeposit when a parcel is deposited at a relay point.
     * Called automatically when a Delivery transitions to DELIVERED with a relayPointId.
     *
     * @param packetId     UUID of the parcel/packet
     * @param clientId     UUID of the client who will pick it up
     * @param relayPointId UUID of the relay point
     * @param storageFee   daily/periodic storage fee (0.0 if free)
     * @return the persisted RelayDeposit
     */
    Mono<RelayDeposit> createRelayDeposit(UUID packetId, UUID clientId, UUID relayPointId, Double storageFee);

    Flux<RelayDeposit> getDepositsByRelayPointId(UUID relayPointId);
    Flux<RelayDeposit> getDepositsByClientId(UUID clientId);

    /** Deposits of a relay point with the end of their custody period and its reminders (counter view). */
    Flux<RelayDepositStorage> getStorageViewsByRelayPointId(UUID relayPointId);
    Mono<RelayDeposit> markAsRetrieved(UUID id, String otpCode);

    /** D-374: with the counter staff's reason to pass a closed relay (logged with {@code actor}). */
    default Mono<RelayDeposit> markAsRetrieved(UUID id, String otpCode, String overrideReason, UUID actor) {
        return markAsRetrieved(id, otpCode);
    }

    /** One deposit by id (empty when unknown). */
    Mono<RelayDeposit> findById(UUID id);
}
