package com.yowyob.tiibntick.core.auth.application.port.out;

import com.yowyob.tiibntick.core.auth.domain.model.ParcelRules;
import java.util.UUID;
import reactor.core.publisher.Mono;

/** The parcel rules chosen by the administrator of a tenant (never errors: defaults when unreadable). */
public interface IParcelRulesPolicy {

    Mono<ParcelRules> rulesOf(UUID tenantId);

    /** How the fee of a change of place after the pickup is computed (D-342); defaults when unreadable. */
    default Mono<com.yowyob.tiibntick.core.auth.domain.model.DestinationChangeRules> destinationChangeRulesOf(UUID tenantId) {
        return Mono.just(com.yowyob.tiibntick.core.auth.domain.model.DestinationChangeRules.defaults());
    }
}
