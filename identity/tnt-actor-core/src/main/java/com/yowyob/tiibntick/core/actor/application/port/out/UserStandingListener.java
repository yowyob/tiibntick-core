package com.yowyob.tiibntick.core.actor.application.port.out;

import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import com.yowyob.tiibntick.core.auth.domain.model.AccountStatus;
import reactor.core.publisher.Mono;

/**
 * Reacts to a change of a person's standing after it is recorded: forget the cached standing, tell the other products
 * (Kafka, L5), notify the person. An implementation must not fail the sanction: errors are logged by the caller.
 */
public interface UserStandingListener {

    /**
     * @param immediate the administrator asked to stop the person's ongoing missions at once (D-257 Q16); false means
     *                  they finish the missions already started
     */
    Mono<Void> onStandingChanged(TntUser before, TntUser after, AccountStatus previous, boolean immediate);

    /**
     * Called BEFORE the standing is changed (decision D-378, audit IDF-010). Unlike {@link #onStandingChanged}, a failure
     * here stops the change: the administration journal must be written first, and when it cannot be, the sanction is
     * refused (503) with no effect. The default does nothing.
     *
     * @param decidedBy the administrator, {@code null} when no administrator is behind the change
     */
    default Mono<Void> beforeStandingChange(TntUser before, AccountStatus previous, AccountStatus to, String reason,
                                            java.time.Instant until, boolean immediate, java.util.UUID decidedBy) {
        return Mono.empty();
    }
}
