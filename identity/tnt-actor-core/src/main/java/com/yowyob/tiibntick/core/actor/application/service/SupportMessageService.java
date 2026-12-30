package com.yowyob.tiibntick.core.actor.application.service;

import com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository;
import com.yowyob.tiibntick.core.actor.domain.exception.AccountStandingException;
import com.yowyob.tiibntick.core.actor.domain.exception.AccountStandingException.Kind;
import com.yowyob.tiibntick.core.actor.domain.model.SupportMessage;
import java.time.Duration;
import java.util.UUID;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * The one route a sanctioned person can always use (D-257 Q7): a message to the support, read in the administration.
 * Limited to a few messages an hour so that the route cannot be used to flood the support.
 */
@Service
public class SupportMessageService {

    static final int MAX_BODY = 2000;
    static final int MAX_PER_HOUR = 5;

    private final ITntUserRepository users;

    public SupportMessageService(ITntUserRepository users) {
        this.users = users;
    }

    public Mono<SupportMessage> send(UUID userId, String body) {
        String text = body == null ? "" : body.strip();
        if (text.isEmpty() || text.length() > MAX_BODY) {
            return Mono.error(new AccountStandingException(Kind.INVALID, "A message of 1 to " + MAX_BODY + " characters is required"));
        }
        return users.countRecentSupportMessages(userId, Duration.ofHours(1))
                .flatMap(n -> n >= MAX_PER_HOUR
                        ? Mono.<SupportMessage>error(new AccountStandingException(Kind.CONFLICT,
                                "Too many messages: at most " + MAX_PER_HOUR + " an hour"))
                        : users.addSupportMessage(userId, text));
    }

    public Flux<SupportMessage> list(boolean onlyOpen, int limit, int offset) {
        return users.supportMessages(onlyOpen, Math.min(Math.max(limit, 1), 200), Math.max(offset, 0));
    }

    public Mono<SupportMessage> markHandled(UUID messageId, UUID by) {
        return users.markSupportMessageHandled(messageId, by)
                .switchIfEmpty(Mono.error(new AccountStandingException(Kind.NOT_FOUND, "Unknown or already handled message")));
    }
}
