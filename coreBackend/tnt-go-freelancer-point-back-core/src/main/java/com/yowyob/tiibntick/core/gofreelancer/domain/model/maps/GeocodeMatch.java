package com.yowyob.tiibntick.core.gofreelancer.domain.model.maps;

/** An address found for a free text (Yowyob Location &amp; Maps {@code geocode/forward}). */
public record GeocodeMatch(String address, double lat, double lon, Double confidence) {
}
