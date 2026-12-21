package com.yowyob.tiibntick.core.gofreelancer.domain.model.maps;

/** The address nearest to a point; absent from the port's answer when nothing is near. */
public record ReverseGeocode(String address, double lat, double lon, Double distanceMeters) {
}
