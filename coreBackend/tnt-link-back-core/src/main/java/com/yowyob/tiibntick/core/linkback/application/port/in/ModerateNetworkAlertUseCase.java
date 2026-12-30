package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.linkback.domain.model.NetworkAlert;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/** Moderation of community alerts: an administrator removes one (with a reason), and the lifetime sweep. */
public interface ModerateNetworkAlertUseCase {

    Mono<NetworkAlert> archive(UUID tenantId, UUID administratorId, UUID alertId, String reason);

    /** Marks as expired every active alert whose lifetime is over; returns how many. */
    Mono<Long> expireDueAlerts(Instant now);
}
