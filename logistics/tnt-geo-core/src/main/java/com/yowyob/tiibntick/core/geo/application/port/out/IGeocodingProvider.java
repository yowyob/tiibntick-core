package com.yowyob.tiibntick.core.geo.application.port.out;

import com.yowyob.tiibntick.core.geo.domain.model.AddressResult;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Outbound port: where addresses are turned into coordinates and back. Two providers exist, chosen by
 * {@code tnt.geo.provider}: {@code maas} (default; Yowyob Location &amp; Maps, called with the user's token and the
 * Kernel client credentials, provided by the Link module) and {@code nominatim} (public OpenStreetMap, kept for
 * installations without access to MAAS; D-237).
 *
 * Author: MANFOUO Braun
 */
public interface IGeocodingProvider {

    Mono<AddressResult> geocode(String address, String cityCode);

    Mono<AddressResult> reverseGeocode(GeoPoint point);

    Flux<AddressResult> searchNearby(GeoPoint center, double radiusKm);
}
