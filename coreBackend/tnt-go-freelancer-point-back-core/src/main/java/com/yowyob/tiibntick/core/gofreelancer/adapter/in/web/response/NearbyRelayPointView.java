package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response;

/**
 * A relay point close to a position (D-226): the public view plus the distance in kilometres, in a straight line
 * ({@code distanceKind} = {@code STRAIGHT}); the road distance is asked from the route service for a chosen relay.
 */
public record NearbyRelayPointView(RelayPointPublicView relayPoint, double distanceKm, String distanceKind) {
}
