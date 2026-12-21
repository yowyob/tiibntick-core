package com.yowyob.tiibntick.core.gofreelancer.domain.model.maps;

/** A place proposed while typing (Yowyob Location &amp; Maps {@code places/autocomplete}). */
public record PlaceSuggestion(String label, String ref, Double lat, Double lon, String category, String address) {
}
