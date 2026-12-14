package com.yowyob.tiibntick.core.gofreelancer.adapter.out.notification;

import com.yowyob.tiibntick.core.notify.application.port.out.IUserPresencePort;
import com.yowyob.tiibntick.core.realtime.application.port.in.IGetPresenceUseCase;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Tells the notifier whether a person is using the app right now, from the realtime presence: online and seen
 * within the last two minutes. Used to skip a mobile push the person would only see twice.
 */
@Component
public class GofpPresenceAdapter implements IUserPresencePort {

    static final long ACTIVE_WITHIN_SECONDS = 120;

    private final ObjectProvider<IGetPresenceUseCase> presence;

    public GofpPresenceAdapter(ObjectProvider<IGetPresenceUseCase> presence) {
        this.presence = presence;
    }

    @Override
    public Mono<Boolean> isActiveNow(String tenantId, UUID userId) {
        IGetPresenceUseCase use = presence.getIfAvailable();
        if (use == null || tenantId == null || userId == null) {
            return Mono.just(false);
        }
        return use.getPresence(userId.toString(), tenantId)
                .map(p -> p.isOnline() && p.getLastSeenAt() != null
                        && p.getLastSeenAt().isAfter(LocalDateTime.now().minusSeconds(ACTIVE_WITHIN_SECONDS)))
                .defaultIfEmpty(false);
    }
}
