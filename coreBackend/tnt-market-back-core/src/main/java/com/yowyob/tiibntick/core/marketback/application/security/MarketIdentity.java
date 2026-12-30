package com.yowyob.tiibntick.core.marketback.application.security;

import com.yowyob.tiibntick.core.actor.application.port.out.IKernelActorPort;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * The identifiers by which a Market resource may designate the person who calls (D-233): their account, the actor of
 * the token, their organization and agency, and, as a last resort, the business actor the Kernel returns for them. A
 * provider or client id stored on a resource proves the person is that party when it is one of these.
 */
@Component
public class MarketIdentity {

    private static final Logger log = LoggerFactory.getLogger(MarketIdentity.class);

    private final IKernelActorPort actors;

    public MarketIdentity(IKernelActorPort actors) {
        this.actors = actors;
    }

    /** Identifiers read from the token only (no remote call). */
    public static Set<UUID> fromToken(TntSecurityContext ctx) {
        Set<UUID> ids = new HashSet<>();
        add(ids, ctx.userId());
        add(ids, ctx.kernelActorId()); // the actor of the token (LMA-033: this line used to add the account a second time)
        add(ids, ctx.organizationId());
        add(ids, ctx.agencyId());
        return ids;
    }

    /** The token identifiers plus the Kernel business actor of the caller (empty when the Kernel does not answer). */
    public Mono<Set<UUID>> all(TntSecurityContext ctx) {
        Set<UUID> ids = fromToken(ctx);
        return actors.findCurrent()
                .map(actor -> {
                    add(ids, actor.id());
                    add(ids, actor.actorId());
                    return ids;
                })
                .onErrorResume(e -> {
                    log.debug("Kernel business actor unavailable for user {}: {}", ctx.userId(), e.toString());
                    return Mono.empty();
                })
                .defaultIfEmpty(ids);
    }

    /** Whether the caller is, or acts for, this actor id. */
    public Mono<Boolean> controls(TntSecurityContext ctx, UUID actorId) {
        if (actorId == null) {
            return Mono.just(false);
        }
        if (fromToken(ctx).contains(actorId)) {
            return Mono.just(true);
        }
        return all(ctx).map(ids -> ids.contains(actorId));
    }

    private static void add(Set<UUID> ids, UUID id) {
        if (id != null) {
            ids.add(id);
        }
    }
}
