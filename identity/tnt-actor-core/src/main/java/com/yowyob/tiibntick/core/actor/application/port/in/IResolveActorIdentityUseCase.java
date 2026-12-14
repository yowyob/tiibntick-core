package com.yowyob.tiibntick.core.actor.application.port.in;

import com.yowyob.tiibntick.core.actor.domain.model.ActorIdentitySummary;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Resolves an actor's human-facing identity (display name, phone, email)
 * from the Kernel. Useful to ANY module that needs to show a name instead of
 * a bare UUID — not Link-specific, kept here in tnt-actor-core rather than
 * duplicated per-product.
 */
public interface IResolveActorIdentityUseCase {

    Mono<ActorIdentitySummary> resolve(UUID actorId);

    /**
     * Resolves the identity of the <b>authenticated caller</b> (Kernel {@code GET /api/actors/me},
     * with the caller's bearer). Preferred over {@link #resolve(UUID)} for "my profile" endpoints,
     * since the Kernel has no by-id actor lookup.
     */
    Mono<ActorIdentitySummary> resolveCurrent();

    /**
     * The address where the <b>authenticated caller</b> reads their mail ({@code KernelUserAccount.mailbox()}, from
     * the Kernel {@code GET /api/users/me} with the caller's bearer). Empty when the Kernel gives none or cannot be
     * reached: a caller must never fail because of it. It exists because the Kernel offers no way to read
     * another person's address, so a notification can only be addressed to the person making the request.
     */
    Mono<String> resolveCurrentMailbox();

    /**
     * Where the caller can be reached: {@link #resolveCurrentMailbox() mailbox} and the phone of their account.
     * Empty when the account cannot be read; never fails a caller. Defaults to the mailbox alone.
     */
    default Mono<com.yowyob.tiibntick.core.actor.domain.model.ActorContact> resolveCurrentContact() {
        return resolveCurrentMailbox()
                .map(m -> new com.yowyob.tiibntick.core.actor.domain.model.ActorContact(m, null));
    }
}
