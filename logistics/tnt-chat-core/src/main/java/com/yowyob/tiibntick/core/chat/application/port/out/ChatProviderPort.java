package com.yowyob.tiibntick.core.chat.application.port.out;

import com.yowyob.tiibntick.core.chat.domain.model.Conversation;
import com.yowyob.tiibntick.core.chat.domain.model.Message;
import com.yowyob.tiibntick.core.chat.domain.model.ParticipantRef;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Seam for an external chat service (hosted messaging, a product's own server…). Every fact of the conversation is
 * told here after it is stored, so an external service can mirror the chat — or, later, take over the store behind
 * {@code ChatStore} — without any coreBackend changing: they only call the chat use case. The default does nothing.
 * A failure here is logged and never fails the operation that caused it.
 */
public interface ChatProviderPort {

    default Mono<Void> conversationOpened(Conversation conversation, List<ParticipantRef> participants) {
        return Mono.empty();
    }

    default Mono<Void> messagePosted(Conversation conversation, Message message) {
        return Mono.empty();
    }

    default Mono<Void> messageEdited(Conversation conversation, Message message) {
        return Mono.empty();
    }

    default Mono<Void> messageRemoved(Conversation conversation, Message message) {
        return Mono.empty();
    }

    default Mono<Void> conversationClosed(Conversation conversation) {
        return Mono.empty();
    }

    default Mono<Void> conversationReopened(Conversation conversation) {
        return Mono.empty();
    }
}
