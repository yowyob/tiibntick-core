package com.yowyob.tiibntick.core.delivery.application.port.out;

import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * Readable names for the identifiers of an administrator's list ({@code sender_name}, {@code client_name},
 * {@code delivery_person_name}, {@code relay_name}). The names live in the product backends (Go-Freelancer), above
 * this module: the implementation is theirs, and without one the lists simply carry no name.
 */
public interface AdminNameDirectoryPort {

    /**
     * @param ids identifiers met in the rows (users, freelancers, relay points, hubs), any of them possibly unknown
     * @return a display name per known identifier; unknown ones are absent
     */
    Mono<Map<UUID, String>> names(Collection<UUID> ids);
}
