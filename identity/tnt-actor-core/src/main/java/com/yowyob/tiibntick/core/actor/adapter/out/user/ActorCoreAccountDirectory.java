package com.yowyob.tiibntick.core.actor.adapter.out.user;

import com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository;
import com.yowyob.tiibntick.core.auth.application.port.out.ITntAccountDirectory;
import com.yowyob.tiibntick.core.auth.domain.model.AccountSnapshot;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** Implements the authentication layer's {@link ITntAccountDirectory} on top of the person registry. */
@Component
public class ActorCoreAccountDirectory implements ITntAccountDirectory {

    private final ITntUserRepository users;
    private final Clock clock = Clock.systemUTC();

    private com.yowyob.tiibntick.core.actor.application.service.AccountWelcomeHook welcome;

    public ActorCoreAccountDirectory(ITntUserRepository users) {
        this.users = users;
    }

    /** Optional: without it nobody is welcomed (unit slices). */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setWelcome(com.yowyob.tiibntick.core.actor.application.service.AccountWelcomeHook welcome) {
        this.welcome = welcome;
    }

    @Override
    public Mono<AccountSnapshot> touch(UUID userId, UUID tenantId, UUID kernelActorId, String platform) {
        return users.touchReporting(userId, tenantId, kernelActorId, platform)
                .flatMap(t -> (t.created() && welcome != null
                        ? welcome.registered(tenantId, userId, kernelActorId, platform) : Mono.<Void>empty())
                        .thenReturn(t.user()))
                .map(u -> new AccountSnapshot(
                        u.userId(), u.effectiveStatus(clock.instant()), u.statusReason(), u.statusUntil(),
                        u.identityKycStatus(), u.kernelActorId(), clock.instant()));
    }

    @Override
    public Mono<UUID> kernelActorIdOf(UUID userId) {
        return users.findById(userId).flatMap(u -> Mono.justOrEmpty(u.kernelActorId()));
    }
}
