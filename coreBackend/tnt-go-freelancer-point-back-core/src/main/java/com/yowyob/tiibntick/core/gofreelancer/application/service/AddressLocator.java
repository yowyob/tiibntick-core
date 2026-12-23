package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.common.vo.Address;
import com.yowyob.tiibntick.common.vo.GeoCoordinates;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.GeocodeMatch;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.Comparator;

/**
 * Gives an address its coordinates when the sender typed it without picking a place on the map (D-237).
 *
 * <p>It runs when a shipment is published, that is while the sender's own token is available, so Yowyob Location &amp;
 * Maps can be asked on his behalf. The coordinates are then stored with the announcement, and the matching (which runs
 * later, on an event, with nobody's token) never has to geocode. Best effort: an address that cannot be located is
 * left as it is, never given a made-up position.</p>
 */
@Slf4j
@Service
public class AddressLocator {

    /** Below this, MAAS is guessing (a district is enough for a matching radius of kilometres, a random street is not). */
    static final double MIN_CONFIDENCE = 0.3;

    private final MapsService maps;

    public AddressLocator(MapsService maps) {
        this.maps = maps;
    }

    /** The address, located; the same instance when it already has usable coordinates or cannot be located. */
    public Mono<Address> located(Address address) {
        if (address == null || hasPosition(address)) return Mono.justOrEmpty(address);
        return maps.geocode(address.toDisplayString())
                .filter(m -> Double.isFinite(m.lat()) && Double.isFinite(m.lon())
                        && Math.abs(m.lat()) <= 90 && Math.abs(m.lon()) <= 180 && !(m.lat() == 0 && m.lon() == 0))
                .filter(m -> m.confidence() == null || m.confidence() >= MIN_CONFIDENCE)
                .collectList()
                .flatMap(list -> list.stream()
                        .max(Comparator.comparingDouble((GeocodeMatch m) -> m.confidence() == null ? 0.5 : m.confidence()))
                        .map(m -> Mono.just(address.withCoordinates(GeoCoordinates.of(m.lat(), m.lon()))))
                        .orElseGet(() -> {
                            log.info("Address '{}' not located by the map service: kept without coordinates", address.toDisplayString());
                            return Mono.just(address);
                        }))
                .onErrorResume(e -> {
                    log.warn("Address '{}' could not be located ({}): kept without coordinates",
                            address.toDisplayString(), e.getMessage());
                    return Mono.just(address);
                });
    }

    private static boolean hasPosition(Address a) {
        return a.getCoordinates().map(c -> !(c.getLatitude() == 0 && c.getLongitude() == 0)).orElse(false);
    }
}
