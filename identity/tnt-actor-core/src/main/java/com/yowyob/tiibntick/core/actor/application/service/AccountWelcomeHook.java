package com.yowyob.tiibntick.core.actor.application.service;

import com.yowyob.tiibntick.core.actor.application.port.out.IAccountWelcomePort;
import com.yowyob.tiibntick.core.actor.application.port.out.IClientProfileRepository;
import com.yowyob.tiibntick.core.actor.application.port.out.IDelivererRepository;
import com.yowyob.tiibntick.core.actor.application.port.out.IFreelancerRepository;
import com.yowyob.tiibntick.core.actor.application.port.out.IRelayOperatorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * What happens when the person registry sees someone for the very first time: the short generic welcome (D-262 Q6).
 * It never delays or fails the request that triggered it: the welcome runs on its own subscription.
 *
 * <p>When the registry goes live every existing account gets its row at its next request. Those people are not new:
 * a person who already holds a profile is not welcomed again (their profile welcome was sent when it was created).
 */
@Component
public class AccountWelcomeHook {

    private static final Logger log = LoggerFactory.getLogger(AccountWelcomeHook.class);

    private final ObjectProvider<IAccountWelcomePort> port;
    private final ObjectProvider<IClientProfileRepository> clients;
    private final ObjectProvider<IDelivererRepository> deliverers;
    private final ObjectProvider<IFreelancerRepository> freelancers;
    private final ObjectProvider<IRelayOperatorRepository> relayOperators;

    public AccountWelcomeHook(ObjectProvider<IAccountWelcomePort> port,
                              ObjectProvider<IClientProfileRepository> clients,
                              ObjectProvider<IDelivererRepository> deliverers,
                              ObjectProvider<IFreelancerRepository> freelancers,
                              ObjectProvider<IRelayOperatorRepository> relayOperators) {
        this.port = port;
        this.clients = clients;
        this.deliverers = deliverers;
        this.freelancers = freelancers;
        this.relayOperators = relayOperators;
    }

    /** Completes immediately; the welcome is sent in the background. */
    public Mono<Void> registered(UUID tenantId, UUID userId, UUID kernelActorId, String platform) {
        IAccountWelcomePort welcomePort = port.getIfAvailable();
        if (welcomePort == null || userId == null) {
            return Mono.empty();
        }
        return Mono.deferContextual(ctx -> {
            Mono<Void> send = alreadyKnown(kernelActorId)
                    .flatMap(known -> known
                            ? Mono.<Void>fromRunnable(() -> log.debug("Person {} already holds a profile: no account welcome", userId))
                            : welcomePort.welcome(new IAccountWelcomePort.Registered(tenantId, userId, platform)))
                    .onErrorResume(e -> {
                        log.warn("Account welcome of {} could not be sent: {}", userId, e.getMessage());
                        return Mono.empty();
                    });
            send.contextWrite(ctx).subscribe(null, e -> log.warn("Account welcome failed for {}: {}", userId, e.getMessage()));
            return Mono.empty();
        });
    }

    /** True when the person already holds a profile, whatever the role or the tenant. Unknown actor id: not known. */
    private Mono<Boolean> alreadyKnown(UUID actorId) {
        if (actorId == null) {
            return Mono.just(false);
        }
        IClientProfileRepository c = clients.getIfAvailable();
        IDelivererRepository d = deliverers.getIfAvailable();
        IFreelancerRepository f = freelancers.getIfAvailable();
        IRelayOperatorRepository r = relayOperators.getIfAvailable();
        return Mono.zip(
                        c == null ? Mono.just(false) : c.findFirstByActorId(actorId).hasElement(),
                        d == null ? Mono.just(false) : d.findFirstByActorId(actorId).hasElement(),
                        f == null ? Mono.just(false) : f.findFirstByActorId(actorId).hasElement(),
                        r == null ? Mono.just(false) : r.findFirstByActorId(actorId).hasElement())
                .map(t -> t.getT1() || t.getT2() || t.getT3() || t.getT4())
                // a registry that cannot tell is not a reason to welcome someone twice: say "known"
                .onErrorReturn(true);
    }
}
