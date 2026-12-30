package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.linkback.domain.model.NetworkAlert;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface ConfirmNetworkAlertUseCase {
    /** One confirmation per person, never on one's own report. */
    Mono<NetworkAlert> confirm(UUID tenantId, UUID actorId, UUID alertId);
}
