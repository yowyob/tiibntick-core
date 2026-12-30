package com.yowyob.tiibntick.core.linkback.application.port.in.result;

import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;

import java.util.List;
import java.util.UUID;

/**
 * Composed read-model for a network node's full profile — assembles the
 * node's own state with data resolved from tnt-actor-core (identity, rating),
 * tnt-delivery-core (delivery/flow counts) and this module's own DaoZone/
 * TrustLink aggregates. Nothing here is stored redundantly; it's recomputed
 * on every read.
 */
public record NetworkNodeProfileResult(
        NetworkNode node,
        String displayName,
        String phoneNumber,
        String email,
        Double rating,
        Integer reviewCount,
        Long deliveryCount,
        Long activeFlows,
        List<UUID> containingZoneIds,
        long endorsementCount
) {

    /**
     * The profile as {@code viewer} may see it: empty when they may not see the node at all; for anybody but the
     * owner the phone number, e-mail address and the zones the node is in are left out (the zones would give the
     * position away), and the position is the one the viewer is allowed.
     */
    public java.util.Optional<NetworkNodeProfileResult> forViewer(
            com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer viewer) {
        return com.yowyob.tiibntick.core.linkback.domain.model.NodeVisibility.forViewer(node, viewer).map(visible -> {
            boolean owner = viewer.isConnected() && node.isOwnedBy(viewer.actorId());
            return new NetworkNodeProfileResult(visible, displayName, owner ? phoneNumber : null,
                    owner ? email : null, rating, reviewCount, deliveryCount, activeFlows,
                    owner ? containingZoneIds : List.of(), endorsementCount);
        });
    }
}
