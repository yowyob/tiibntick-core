package com.yowyob.tiibntick.core.chat.support;

import com.yowyob.tiibntick.core.chat.application.port.out.ChatParticipationPolicy;
import com.yowyob.tiibntick.core.chat.domain.model.ChatAccess;
import com.yowyob.tiibntick.core.chat.domain.model.ParticipantRef;
import com.yowyob.tiibntick.core.chat.domain.model.ThreadRef;
import org.springframework.security.access.AccessDeniedException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * Test policy shaped like the Go negotiation: a context has one owner (the "client") and answerers; the owner names
 * the answerer they talk to, an answerer only ever talks in their own thread.
 */
public class NegotiationLikePolicy implements ChatParticipationPolicy {

    public static final String TYPE = "NEGOTIATION";
    public final UUID owner = UUID.randomUUID();
    public final UUID contextId = UUID.randomUUID();
    public final List<UUID> answerers;

    public NegotiationLikePolicy(UUID... answerers) {
        this.answerers = List.of(answerers);
    }

    @Override
    public boolean supports(String contextType) {
        return TYPE.equals(contextType);
    }

    @Override
    public Mono<ChatAccess> authorize(String contextType, UUID id, UUID caller, UUID with) {
        if (!contextId.equals(id)) {
            return Mono.error(new IllegalArgumentException("Unknown context: " + id));
        }
        if (caller.equals(owner)) {
            if (with == null) {
                return Mono.error(new IllegalArgumentException("with is required to open a conversation"));
            }
            if (!answerers.contains(with)) {
                return Mono.error(new AccessDeniedException("This person has not answered"));
            }
            return Mono.just(new ChatAccess("CLIENT", with,
                    List.of(new ParticipantRef(owner, "CLIENT"), new ParticipantRef(with, "FREELANCER"))));
        }
        if (answerers.contains(caller)) {
            return Mono.just(new ChatAccess("FREELANCER", caller,
                    List.of(new ParticipantRef(owner, "CLIENT"), new ParticipantRef(caller, "FREELANCER"))));
        }
        return Mono.error(new AccessDeniedException("Only the owner and the answerers may use this conversation"));
    }

    @Override
    public Flux<ThreadRef> threads(String contextType, UUID id, UUID caller) {
        if (caller.equals(owner)) {
            return Flux.fromIterable(answerers).map(a -> new ThreadRef(a, a));
        }
        return answerers.contains(caller) ? Flux.just(new ThreadRef(caller, caller))
                : Flux.error(new AccessDeniedException("Only the owner and the answerers may use this conversation"));
    }
}
