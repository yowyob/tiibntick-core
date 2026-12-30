package com.yowyob.tiibntick.core.actor.application.service;

import com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository;
import com.yowyob.tiibntick.core.auth.application.port.out.IIdentityVerificationStats;
import java.util.UUID;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class IdentityVerificationStatsService implements IIdentityVerificationStats {

    private final ITntUserRepository users;

    public IdentityVerificationStatsService(ITntUserRepository users) {
        this.users = users;
    }

    @Override
    public Mono<Long> deliverersWithoutVerifiedIdentity(UUID tenantId) {
        return users.countDeliverersWithoutVerifiedIdentity(tenantId);
    }

    @Override
    public Mono<Long> relayOperatorsWithoutVerifiedIdentity(UUID tenantId) {
        return users.countRelayOperatorsWithoutVerifiedIdentity(tenantId);
    }
}
