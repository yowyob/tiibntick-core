package com.yowyob.tiibntick.core.chat.application.port.out;

import com.yowyob.tiibntick.core.chat.domain.model.ChatAccess;
import com.yowyob.tiibntick.core.chat.domain.model.ThreadRef;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Who may take part in the conversations of one kind of context. The chat does not know announcements, deliveries or
 * tickets: each product module registers one policy per {@code contextType} it uses and answers, for a caller, either
 * the access they have or an error ({@code AccessDeniedException} for a stranger, {@code IllegalArgumentException} for
 * an unknown context or a missing {@code with}).
 */
public interface ChatParticipationPolicy {

    /** Whether this policy rules the given kind of context. */
    boolean supports(String contextType);

    /**
     * @param with the other side the caller wants to talk to, when the context holds several conversations (a client
     *             names a delivery person); ignored when the caller has only one
     */
    Mono<ChatAccess> authorize(String contextType, UUID contextId, UUID caller, UUID with);

    /** The conversations of this context the caller takes part in (a client sees one per answering person). */
    Flux<ThreadRef> threads(String contextType, UUID contextId, UUID caller);
}
