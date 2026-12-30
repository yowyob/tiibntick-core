package com.yowyob.tiibntick.core.auth.application.port.out;

import com.yowyob.tiibntick.core.auth.domain.model.AccountSnapshot;
import java.util.UUID;
import reactor.core.publisher.Mono;

/**
 * Port of the person registry (D-257). Declared here (L1) and implemented in {@code tnt-actor-core} (L2), like
 * {@link IYowAuthTntAdapter}, so that authentication never depends on a higher layer.
 */
public interface ITntAccountDirectory {

    /**
     * Records that the person is using the platform and returns their standing. Creates the row at the first request
     * ({@code INSERT … ON CONFLICT DO NOTHING}), records the Kernel actor id when it is still unknown (never
     * overwrites a known one) and refreshes the last-seen date at most once an hour.
     *
     * @param userId         the Kernel account id (JWT {@code sub})
     * @param tenantId       the tenant of the token
     * @param kernelActorId  the Kernel actor id (JWT claim {@code actor}); may be {@code null}
     * @param platform       the calling platform when known (Go, POINT…), else {@code null}
     */
    Mono<AccountSnapshot> touch(UUID userId, UUID tenantId, UUID kernelActorId, String platform);

    /**
     * {@link #touch(UUID, UUID, UUID, String)} for the signed-in person. The Kernel actor id is read here, in the
     * identity package, and never by a caller (D-259: the actor id is not an identity).
     */
    default Mono<AccountSnapshot> touch(com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity identity,
                                        String platform) {
        return touch(identity.userId(), identity.tenantId(), identity.kernelActorId(), platform);
    }

    /** The Kernel actor id recorded for the person; empty when the person never connected since the registry exists. */
    Mono<UUID> kernelActorIdOf(UUID userId);
}
