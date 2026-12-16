package com.yowyob.tiibntick.core.chat.adapter.out.noop;

import com.yowyob.tiibntick.core.chat.application.port.out.ChatAuthorDirectory;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/** Default: no names. A product that keeps profiles provides its own directory. */
public class NoOpChatAuthorDirectory implements ChatAuthorDirectory {
    @Override
    public Mono<Map<UUID, AuthorName>> names(Collection<UUID> userIds) {
        return Mono.just(Map.of());
    }
}
