package com.yowyob.tiibntick.core.billing.wallet.application.port.out;

import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Outbound port: the agency (organisation) a courier works for, empty for an independent courier (D-367). Owned by the
 * wallet module, implemented by the assembly, which knows the agencies' staff. Optional: without an implementation no
 * agency share is taken.
 */
public interface ICourierAgencyPort {

    Mono<UUID> agencyOf(UUID tenantId, UUID courierActorId);
}
