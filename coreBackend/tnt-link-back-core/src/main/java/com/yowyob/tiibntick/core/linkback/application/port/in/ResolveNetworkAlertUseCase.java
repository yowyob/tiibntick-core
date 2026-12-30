package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.linkback.domain.model.NetworkAlert;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface ResolveNetworkAlertUseCase {
    /** Only the person who reported the alert closes it; administrators use {@code archive}. */
    Mono<NetworkAlert> resolve(UUID tenantId, UUID actorId, UUID alertId);
}
