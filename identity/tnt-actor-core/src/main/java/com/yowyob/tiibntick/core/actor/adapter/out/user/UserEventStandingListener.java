package com.yowyob.tiibntick.core.actor.adapter.out.user;

import com.yowyob.tiibntick.core.actor.application.port.out.IUserEventPublisher;
import com.yowyob.tiibntick.core.actor.application.port.out.UserStandingListener;
import com.yowyob.tiibntick.core.actor.domain.event.UserStandingChangedEvent;
import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import com.yowyob.tiibntick.core.auth.domain.model.AccountStatus;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** Tells the other products that a person's standing changed (aggregate {@code user}). */
@Component
public class UserEventStandingListener implements UserStandingListener {

    private final ObjectProvider<IUserEventPublisher> publisher;

    public UserEventStandingListener(ObjectProvider<IUserEventPublisher> publisher) {
        this.publisher = publisher;
    }

    @Override
    public Mono<Void> onStandingChanged(TntUser before, TntUser after, AccountStatus previous, boolean immediate) {
        IUserEventPublisher p = publisher.getIfAvailable();
        if (p == null) {
            return Mono.empty();
        }
        return p.publishStandingChanged(new UserStandingChangedEvent(UUID.randomUUID(), after.userId(),
                after.firstSeenTenantId(), previous.name(), after.status().name(), after.statusReason(),
                after.statusUntil(), immediate, after.statusDecidedBy(), Instant.now()));
    }
}
