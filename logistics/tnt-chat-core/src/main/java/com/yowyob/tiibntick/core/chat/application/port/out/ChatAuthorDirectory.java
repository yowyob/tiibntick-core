package com.yowyob.tiibntick.core.chat.application.port.out;

import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/** Display names of message authors, from wherever the product keeps its profiles. Without one, names are empty. */
public interface ChatAuthorDirectory {

    record AuthorName(String firstName, String lastName) {
    }

    Mono<Map<UUID, AuthorName>> names(Collection<UUID> userIds);
}
