package com.yowyob.tiibntick.core.linkback.domain.model;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;

import java.util.Optional;

/**
 * What a viewer is allowed to see of a node (D-241):
 * <ul>
 *   <li>fixed places (relay points, agency hubs...) are public and exact;</li>
 *   <li>the owner always sees their own node exactly;</li>
 *   <li>a node hidden by an administrator, or whose owner's account is suspended or banned, is hidden from everybody
 *       else;</li>
 *   <li>a moving actor is shown only if they chose to share: rounded for a visitor and for
 *       {@link LocationSharing#APPROXIMATE}, exact for a connected viewer only when they chose
 *       {@link LocationSharing#EXACT}.</li>
 * </ul>
 */
public final class NodeVisibility {

    /** About 330 m of latitude: the grid a connected viewer sees for an approximate position. */
    static final double APPROXIMATE_GRID_DEGREES = 0.003;
    /** About 1.1 km: the grid a visitor sees. */
    static final double VISITOR_GRID_DEGREES = 0.01;

    private NodeVisibility() {
    }

    /** The node as the viewer may see it, or empty when the viewer must not see it at all. */
    public static Optional<NetworkNode> forViewer(NetworkNode node, NodeViewer viewer) {
        if (viewer.isConnected() && node.isOwnedBy(viewer.actorId())) {
            return Optional.of(node);
        }
        if (node.isHiddenByAdmin() || node.isHiddenByStanding()) {
            return Optional.empty();
        }
        if (node.getRefType().isFixedPlace() || node.getLastKnownLocation() == null) {
            return Optional.of(node);
        }
        LocationSharing sharing = node.getLocationSharing();
        if (sharing == LocationSharing.OFF) {
            return Optional.empty();
        }
        if (sharing == LocationSharing.EXACT && viewer.isConnected()) {
            return Optional.of(node);
        }
        double grid = viewer.isConnected() ? APPROXIMATE_GRID_DEGREES : VISITOR_GRID_DEGREES;
        return Optional.of(node.withLocation(blur(node.getLastKnownLocation(), grid), null));
    }

    /** Snaps a point to the centre of its grid cell: nearby positions become the same point. */
    /**
     * What members of the same Kernel organization or agency see of each other (D-255): everyone, at their exact
     * position, whatever their public sharing mode is. Only an administrator's moderation hides a member, and a node
     * with no known position cannot be placed. A member whose account is suspended or banned is hidden too.
     */
    public static Optional<NetworkNode> forMember(NetworkNode node) {
        if (node.isHiddenByAdmin() || node.isHiddenByStanding() || node.getLastKnownLocation() == null) {
            return Optional.empty();
        }
        return Optional.of(node);
    }

    public static GeoPoint blur(GeoPoint point, double gridDegrees) {
        double lat = (Math.floor(point.latitude() / gridDegrees) + 0.5) * gridDegrees;
        double lng = (Math.floor(point.longitude() / gridDegrees) + 0.5) * gridDegrees;
        return GeoPoint.of(round6(lat), round6(lng));
    }

    private static double round6(double v) {
        return Math.round(v * 1_000_000d) / 1_000_000d;
    }
}
