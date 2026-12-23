package com.yowyob.tiibntick.core.gofreelancer.application.port.out;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.GeocodeMatch;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.LatLon;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.MapTile;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.PlaceSuggestion;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.ReverseGeocode;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.RouteEstimate;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Outbound port to the Yowyob Location &amp; Maps Platform (MAAS, {@code map.yowyob.com}), D-226.
 *
 * <p>Every call is made with the Kernel token of the user being served (never a service account); an implementation
 * must answer 401 without calling MAAS when the request carries no user token.</p>
 */
public interface IMapsPort {

    Flux<PlaceSuggestion> autocomplete(String prefix, Double lat, Double lon);

    /** Full-text place search ({@code places/search}); {@code category} and {@code radiusMeters} are optional filters. */
    Flux<PlaceSuggestion> search(String query, Double lat, Double lon, String category, Double radiusMeters);

    /** Places around a point ({@code places/nearby}), {@code radiusMeters} metres at most. */
    Flux<PlaceSuggestion> nearby(double lat, double lon, double radiusMeters);

    Flux<GeocodeMatch> geocode(String query);

    /** Empty when nothing is near the point. */
    Mono<ReverseGeocode> reverse(double lat, double lon);

    /** Empty when MAAS finds no route. {@code mode}: CAR, MOTORCYCLE, BICYCLE, PEDESTRIAN or TRUCK. */
    Mono<RouteEstimate> route(List<LatLon> waypoints, String mode);

    /** The {@code styleJson} of a named style, as text, with tile addresses still pointing at MAAS. */
    Mono<String> style(String name);

    Mono<MapTile> tile(String tileSetId, int z, int x, int y);
}
