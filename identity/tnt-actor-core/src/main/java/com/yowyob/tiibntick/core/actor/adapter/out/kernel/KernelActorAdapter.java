package com.yowyob.tiibntick.core.actor.adapter.out.kernel;

import com.yowyob.tiibntick.common.kernel.KernelResponses;
import com.yowyob.tiibntick.core.actor.application.port.out.IKernelActorPort;
import com.yowyob.tiibntick.core.actor.domain.model.KernelActorDto;
import com.yowyob.tiibntick.core.actor.domain.model.KernelBusinessActorDto;
import com.yowyob.tiibntick.core.actor.domain.model.UpdateActorIdentityCommand;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Outbound adapter — Kernel Actor Bridge via reactive HTTP (WebClient).
 *
 * <p>Implements {@link IKernelActorPort} by calling the Yowyob Kernel's
 * {@code actor-controller} REST API. All calls are non-blocking (Reactor Mono),
 * unwrap the Kernel's {@code {success,data,...}} envelope via
 * {@link KernelResponses} (see {@code docs/architecture/decisions.md} ADR-012),
 * and are fail-open: 404 or any error resolves to empty/false rather than
 * propagating — a Kernel-unreachable window must never block actor-profile
 * creation.</p>
 *
 * <p>{@code findCurrent}/{@code updateCurrentIdentity} act on behalf of the caller via
 * {@code kernelUserWebClient} (bearer propagated).</p>
 *
 * <p><b>Known gap</b>: as of the 2026-07-08 Kernel OpenAPI spec, {@code actor-controller}
 * does not document a single-actor-by-id GET endpoint (only {@code POST /api/actors},
 * {@code GET/PUT /api/actors/me}, {@code PUT /api/actors/{actorId}}) — the same gap
 * already found and documented against {@code tnt-resource-core}'s equivalent adapter
 * (see {@code docs/knowledge/known-issues.md} #10). This call may 404 until the Kernel
 * adds one; the fail-open design degrades that to "treat as not found" rather than
 * breaking profile creation.</p>
 *
 * <p>WebClient bean provided by {@code KernelBridgeConfig} (tnt-bootstrap).</p>
 *
 * <p><b>Explicit bean name required</b>: {@code business/tnt-resource-core} has its own,
 * unrelated {@code KernelActorAdapter} class (implementing a different port,
 * {@code KernelActorPort}). Both modules are assembled into the same tnt-bootstrap
 * ApplicationContext, and Spring's default annotation-based bean naming decapitalizes
 * only the simple class name — so two {@code @Component}-annotated classes named
 * {@code KernelActorAdapter} in different packages collide on the same bean name
 * ({@code ConflictingBeanDefinitionException} at context startup) unless disambiguated.
 *
 * @author MANFOUO Braun
 */
@Component("actorCoreKernelActorAdapter")
public class KernelActorAdapter implements IKernelActorPort {

    private static final Logger log = LoggerFactory.getLogger(KernelActorAdapter.class);

    private final WebClient kernelWebClient;
    private final WebClient kernelUserWebClient;

    public KernelActorAdapter(@Qualifier("kernelWebClient") WebClient kernelWebClient,
                              @Qualifier("kernelUserWebClient") WebClient kernelUserWebClient) {
        this.kernelWebClient = kernelWebClient;
        this.kernelUserWebClient = kernelUserWebClient;
    }

    /**
     * The person registry (D-257, D-272), optional so that module tests need no database. It maps a person (the Kernel
     * account id every TiiBnTick table is keyed by) to the Kernel's own actor id, which is what the Kernel's actor routes
     * expect. Calling them with the account id was a latent defect (D-258).
     */
    private com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository users;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setUsers(com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository users) {
        this.users = users;
    }

    /**
     * Reads the Kernel actor of a person. {@code personId} is the account id; it is translated to the Kernel actor id
     * recorded when the person connected. A person known to the registry but never linked yet (connected before the
     * registry existed and not back since) gives an empty result, never a call with a wrong id. An id the registry does
     * not know is passed to the Kernel unchanged (it may already be a Kernel actor id).
     */
    @Override
    public Mono<KernelActorDto> findById(UUID personId) {
        if (users == null) {
            return readKernelActor(personId);
        }
        return users.findById(personId)
                .map(java.util.Optional::of)
                .defaultIfEmpty(java.util.Optional.empty())
                .flatMap(known -> {
                    if (known.isEmpty()) {
                        return readKernelActor(personId);
                    }
                    UUID kernelActorId = known.get().kernelActorId();
                    if (kernelActorId == null) {
                        log.info("Person {} has not connected since the registry exists: Kernel actor id unknown", personId);
                        return Mono.empty();
                    }
                    return readKernelActor(kernelActorId);
                });
    }

    private Mono<KernelActorDto> readKernelActor(UUID kernelActorId) {
        var responseSpec = kernelWebClient.get()
                .uri("/api/actors/{id}", kernelActorId)
                .retrieve();
        return KernelResponses.unwrapObject(responseSpec, KernelActorDto.class, log, "findById " + kernelActorId);
    }

    /** True for a person the registry knows (they connected to TiiBnTick); otherwise asks the Kernel as before. */
    @Override
    public Mono<Boolean> exists(UUID personId) {
        if (users == null) {
            return findById(personId).map(dto -> true).defaultIfEmpty(false).onErrorReturn(false);
        }
        return users.findById(personId).map(u -> true)
                .switchIfEmpty(Mono.defer(() -> readKernelActor(personId).map(dto -> true).defaultIfEmpty(false)
                        .onErrorReturn(false)));
    }

    @Override
    public Mono<KernelBusinessActorDto> findCurrent() {
        var responseSpec = kernelUserWebClient.get()
                .uri("/api/actors/me")
                .retrieve();
        return KernelResponses.unwrapObject(responseSpec, KernelBusinessActorDto.class, log, "findCurrent");
    }

    @Override
    public Mono<KernelActorDto> updateCurrentIdentity(UpdateActorIdentityCommand command) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (command.firstName() != null) body.put("firstName", command.firstName());
        if (command.lastName() != null) body.put("lastName", command.lastName());
        if (command.phoneNumber() != null) body.put("phoneNumber", command.phoneNumber());
        var responseSpec = kernelUserWebClient.put()
                .uri("/api/actors/me/identity")
                .bodyValue(body)
                .retrieve();
        return KernelResponses.unwrapObjectOrPropagate(responseSpec, KernelActorDto.class);
    }
}
