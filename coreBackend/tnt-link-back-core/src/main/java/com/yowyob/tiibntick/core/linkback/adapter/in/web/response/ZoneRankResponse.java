package com.yowyob.tiibntick.core.linkback.adapter.in.web.response;

import com.yowyob.tiibntick.core.linkback.application.port.in.ManageReputationUseCase.RankedNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeVisibility;

import java.util.List;
import java.util.UUID;

/**
 * A courier in a zone ranking. {@code displayName} is the name the node shows on the map, given only when the caller
 * may see that node (same rules as the map: a node hidden by an administrator or that does not share stays
 * anonymous); it never carries a phone number or an e-mail.
 */
public record ZoneRankResponse(int rank, UUID nodeId, String refType, UUID refId, String displayName,
                               long verifiedDeliveries, int deliveredTotal, double trustScore, int points,
                               List<String> badges) {

    public static ZoneRankResponse of(RankedNode r, NodeViewer viewer) {
        String name = NodeVisibility.forViewer(r.node(), viewer)
                .map(n -> n.getDisplayName())
                .filter(n -> n != null && !n.isBlank())
                .orElse(null);
        return new ZoneRankResponse(r.rank(), r.node().getId(), r.node().getRefType().name(), r.node().getRefId(), name,
                r.verifiedDeliveries(), r.node().getDeliveredCount(), r.node().getTrustScore(),
                r.node().getGamificationLevel(), r.node().getBadges().stream().sorted().toList());
    }
}
