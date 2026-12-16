package com.yowyob.tiibntick.core.chat.adapter.out.noop;

import com.yowyob.tiibntick.core.chat.application.port.out.ChatNotifier;
import reactor.core.publisher.Mono;

/** Default: nobody is told. A product that owns notification channels provides its own notifier. */
public class NoOpChatNotifier implements ChatNotifier {
    @Override
    public Mono<Void> newMessage(NewMessage notice) {
        return Mono.empty();
    }
}
