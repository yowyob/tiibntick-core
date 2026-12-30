package com.yowyob.tiibntick.core.auth.application.port.out;

import java.util.UUID;
import reactor.core.publisher.Mono;

/** What the administrator sees before switching an identity rule on: how many people it would stop (D-262 Q17). */
public interface IIdentityVerificationStats {

    /** Persons with a deliverer or freelancer profile in the tenant whose identity is not verified yet. */
    Mono<Long> deliverersWithoutVerifiedIdentity(UUID tenantId);

    /** Persons operating a relay point in the tenant whose identity is not verified yet. */
    Mono<Long> relayOperatorsWithoutVerifiedIdentity(UUID tenantId);
}
