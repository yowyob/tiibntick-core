package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.linkback.domain.model.LocationSharing;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Who is on the map, and how precisely: chosen by the person, and moderated by an administrator. */
public interface ManageNodePrivacyUseCase {

    /** The caller's own node: nobody (OFF), approximately, or exactly. */
    Mono<NetworkNode> setLocationSharing(UUID tenantId, UUID actorId, LocationSharing sharing);

    /** Moderation: an administrator hides a node from everybody else, or shows it again. */
    Mono<NetworkNode> setHiddenByAdmin(UUID tenantId, UUID nodeId, boolean hidden);
}
