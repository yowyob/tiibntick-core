package com.yowyob.tiibntick.core.gofreelancer.domain.model.maps;

/** A point on the map, in degrees. */
public record LatLon(double lat, double lon) {
    public LatLon {
        if (!Double.isFinite(lat) || lat < -90 || lat > 90) throw new IllegalArgumentException("lat out of range: " + lat);
        if (!Double.isFinite(lon) || lon < -180 || lon > 180) throw new IllegalArgumentException("lon out of range: " + lon);
    }
}
