package com.yowyob.tiibntick.core.chat.application.port.out;

import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Tells a participant they have a new message (live channel, push when they are away…). Delivered by the product,
 * which knows the notification channels and the language of the person. A failure never fails the message.
 */
public interface ChatNotifier {

    record NewMessage(String contextType, UUID contextId, UUID conversationId, UUID recipientId, UUID senderId,
                      String senderName, String preview) {
    }

    Mono<Void> newMessage(NewMessage notice);
}
