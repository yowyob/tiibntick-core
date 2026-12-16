package com.yowyob.tiibntick.core.gofreelancer.adapter.out.chat;

import com.yowyob.tiibntick.core.chat.application.port.out.ChatAuthorDirectory;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.GofpUserR2dbcRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Display names of chat authors, from the Go mirror of the users. */
@Component
@RequiredArgsConstructor
public class GofpChatAuthorDirectory implements ChatAuthorDirectory {

    private final GofpUserR2dbcRepository users;

    @Override
    public Mono<Map<UUID, AuthorName>> names(Collection<UUID> userIds) {
        return Flux.fromIterable(userIds).concatMap(id -> users.findByCoreUserId(id)
                        .map(u -> Map.entry(id, new AuthorName(u.getFirstName(), u.getLastName()))))
                .collectList().map(entries -> {
                    Map<UUID, AuthorName> names = new HashMap<>();
                    entries.forEach(e -> names.put(e.getKey(), e.getValue()));
                    return names;
                });
    }
}
