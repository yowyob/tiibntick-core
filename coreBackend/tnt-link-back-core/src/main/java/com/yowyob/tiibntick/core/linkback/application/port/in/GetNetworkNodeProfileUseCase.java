package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.linkback.application.port.in.result.NetworkNodeProfileResult;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface GetNetworkNodeProfileUseCase {
    /** A node the viewer may not see is reported as not found; contact details are the owner's only. */
    Mono<NetworkNodeProfileResult> getProfile(UUID tenantId, UUID nodeId,
            com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer viewer);
}
