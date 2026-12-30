package com.yowyob.tiibntick.core.gofreelancer.application.port.out;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayStepCode;
import java.util.UUID;
import reactor.core.publisher.Mono;

/** Codes held by the counter of a relay point for the deposit and exit steps (D-269). */
public interface IRelayStepCodeStore {

    /** The code of this step that has not been used yet, empty when none. */
    Mono<RelayStepCode> findOpen(UUID deliveryId, RelayStepCode.Kind kind);

    /** Stores a new code; when an open one already exists the existing one is returned (two counters never differ). */
    Mono<RelayStepCode> issue(UUID deliveryId, UUID relayPointId, RelayStepCode.Kind kind, String codeHash, String codeEnc);

    /** Closes the step: the code can no longer be read nor used. */
    Mono<Void> consume(UUID deliveryId, RelayStepCode.Kind kind);

    /** A code issued for another relay point than the parcel now is at is dropped, so the right counter can issue. */
    Mono<Void> discardOpenForOtherRelay(UUID deliveryId, RelayStepCode.Kind kind, UUID relayPointId);
}
