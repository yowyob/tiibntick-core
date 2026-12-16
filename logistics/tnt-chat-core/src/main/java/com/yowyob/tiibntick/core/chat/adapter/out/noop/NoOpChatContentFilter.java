package com.yowyob.tiibntick.core.chat.adapter.out.noop;

import com.yowyob.tiibntick.core.chat.application.port.out.ChatContentFilter;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Default: every text goes through unchanged. */
public class NoOpChatContentFilter implements ChatContentFilter {
    @Override
    public Mono<String> screen(String contextType, UUID contextId, UUID sender, String content) {
        return Mono.just(content);
    }
}
