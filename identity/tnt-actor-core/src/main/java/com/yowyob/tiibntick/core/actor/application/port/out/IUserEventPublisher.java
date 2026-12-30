package com.yowyob.tiibntick.core.actor.application.port.out;

import com.yowyob.tiibntick.core.actor.domain.event.UserIdentityChangedEvent;
import com.yowyob.tiibntick.core.actor.domain.event.UserStandingChangedEvent;
import reactor.core.publisher.Mono;

/** Announces changes of a person (aggregate {@code user}) to the other products. */
public interface IUserEventPublisher {
    Mono<Void> publishStandingChanged(UserStandingChangedEvent event);

    Mono<Void> publishIdentityChanged(UserIdentityChangedEvent event);
}
