package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.common.vo.Address;
import com.yowyob.tiibntick.common.vo.GeoCoordinates;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.LatLon;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Optional;

/**
 * Distance and duration of a delivery, decided by the Core (D-226, 2026-12-21).
 *
 * <p>The price of a delivery depends on its distance. The browser used to compute that distance (a public OSRM
 * server) and send it, and the Core took it as is: a client could send 0 km. The Core now computes the route itself
 * from the coordinates of the two addresses, with the Yowyob Location &amp; Maps Platform and the token of the caller.
 * What the browser sent is only a fallback, and never lower than the straight line between the two points.</p>
 */
@Slf4j
@Service
public class RouteMetricsService {

    /** Largest distance a client is believed when the Core cannot compute it itself, in kilometres. */
    static final double MAX_CLIENT_KM = 5_000;
    /** Largest duration a client is believed, in minutes (one week). */
    static final int MAX_CLIENT_MINUTES = 7 * 24 * 60;

    /** @param source {@code MAAS}, {@code CLIENT} (what the browser sent, floored) or {@code NONE} */
    public record RouteMetrics(Double distanceKm, Integer durationMinutes, String source) {
    }

    private final MapsService maps;

    @Autowired
    public RouteMetricsService(MapsService maps) {
        this.maps = maps;
    }

    public Mono<RouteMetrics> resolve(Address pickup, Address delivery, Double clientKm, Integer clientMinutes,
                                      String transportMethod) {
        Double kmFromClient = sane(clientKm);
        Integer minFromClient = clientMinutes != null && clientMinutes >= 0 && clientMinutes <= MAX_CLIENT_MINUTES
                ? clientMinutes : null;
        LatLon from = point(pickup);
        LatLon to = point(delivery);
        if (from == null || to == null) {
            return Mono.just(new RouteMetrics(kmFromClient, minFromClient, kmFromClient == null ? "NONE" : "CLIENT"));
        }
        double straight = haversineKm(from, to);
        Mono<RouteMetrics> fallback = Mono.fromSupplier(() -> new RouteMetrics(
                round2(Math.max(kmFromClient == null ? 0.0 : kmFromClient, straight)), minFromClient, "CLIENT"));
        if (maps == null) return fallback;
        return maps.route(List.of(from, to), MapsService.modeOrDefault(transportMethod))
                .map(r -> new RouteMetrics(round2(Math.max(r.distanceKm(), straight)),
                        (int) Math.max(1, Math.ceil(r.durationMinutes())), "MAAS"))
                .onErrorResume(e -> {
                    log.warn("Route computation failed ({}), using the caller's figures floored at the straight line",
                            e.getMessage());
                    return fallback;
                })
                .switchIfEmpty(fallback);
    }

    private static Double sane(Double km) {
        return km != null && Double.isFinite(km) && km >= 0 && km <= MAX_CLIENT_KM ? km : null;
    }

    private static LatLon point(Address a) {
        if (a == null) return null;
        Optional<GeoCoordinates> c = a.getCoordinates();
        if (c == null || c.isEmpty()) return null;
        try {
            double lat = c.get().getLatitude();
            double lon = c.get().getLongitude();
            if (lat == 0 && lon == 0) return null; // the "no position" placeholder, not a place in the Gulf of Guinea
            return new LatLon(lat, lon);
        } catch (RuntimeException e) {
            return null;
        }
    }

    static double haversineKm(LatLon a, LatLon b) {
        double r = 6371.0088;
        double dLat = Math.toRadians(b.lat() - a.lat());
        double dLon = Math.toRadians(b.lon() - a.lon());
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(a.lat())) * Math.cos(Math.toRadians(b.lat()))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * r * Math.asin(Math.min(1, Math.sqrt(h)));
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
