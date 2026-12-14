package com.yowyob.tiibntick.core.gofreelancer.adapter.out.identity;

import com.yowyob.tiibntick.core.actor.application.port.in.IResolveActorIdentityUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IMailboxPort;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** {@link IMailboxPort} read from the Kernel account of the caller through tnt-actor-core. */
@Component
public class ActorMailboxAdapter implements IMailboxPort {

    private final ObjectProvider<IResolveActorIdentityUseCase> identity;

    public ActorMailboxAdapter(ObjectProvider<IResolveActorIdentityUseCase> identity) {
        this.identity = identity;
    }

    @Override
    public Mono<String[]> currentContact() {
        IResolveActorIdentityUseCase use = identity.getIfAvailable();
        return use == null ? Mono.empty() : use.resolveCurrentContact()
                .map(c -> new String[] {c.mailbox(), c.phone()})
                .onErrorResume(e -> Mono.empty());
    }

    @Override
    public Mono<String> currentMailbox() {
        IResolveActorIdentityUseCase use = identity.getIfAvailable();
        return use == null ? Mono.empty() : use.resolveCurrentMailbox().onErrorResume(e -> Mono.empty());
    }
}
