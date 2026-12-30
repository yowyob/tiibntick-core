package com.yowyob.tiibntick.core.notify.application.port.out;

import java.util.UUID;
import reactor.core.publisher.Mono;

/**
 * Who to write to when an event names an organization or a business actor instead of a person (D-334). The sending
 * engine only writes to people ({@code userId}); an event of the freelance organizations carries the id of the
 * organization, or the Kernel actor id of a member. Empty means the person cannot be found: nothing is sent and the
 * consumer logs it.
 */
public interface IOrgRecipientPort {

    /** The person who owns the freelance organization. */
    Mono<UUID> ownerOf(UUID organizationId);

    /**
     * The person behind a Kernel actor id. An id that is already a person's account id is accepted as it is (some producers
     * name the account, others the actor).
     */
    Mono<UUID> personOf(UUID actorOrUserId);
}
