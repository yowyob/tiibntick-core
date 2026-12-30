package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.gofreelancer.application.service.MapsService;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.GeocodeMatch;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.LatLon;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.PlaceSuggestion;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.ReverseGeocode;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.RouteEstimate;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.common.ratelimit.InMemoryRateLimiter;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import org.springframework.beans.factory.annotation.Value;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;

/**
 * Maps for the Go and POINT frontends, served from the Yowyob Location &amp; Maps Platform with the caller's own
 * Kernel token (D-226). All routes need a signed-in user; the answers hold map data only.
 */
@RestController
@RequestMapping("/api/v1/gofp/maps")
@RequiredArgsConstructor
public class MapsController {

    private static final MediaType STYLE_TYPE = MediaType.APPLICATION_JSON;

    private final MapsService maps;

    /**
     * Each call below is paid for at the map provider: one person cannot send more than {@code per-minute} of them
     * (per instance, expiring counters; tiles and the style are not counted, a map draws dozens of tiles at once).
     * A call without an identified person (platform credentials only) is not counted: there is nobody to blame.
     */
    private final InMemoryRateLimiter limiter = new InMemoryRateLimiter();

    @Value("${tnt.gofp.maps.per-minute:240}")
    private int perMinute = 240;

    <T> Flux<T> limited(TntSecurityContext ctx, Flux<T> call) {
        return allowed(ctx) ? call : Flux.error(tooMany());
    }

    <T> Mono<T> limited(TntSecurityContext ctx, Mono<T> call) {
        return allowed(ctx) ? call : Mono.error(tooMany());
    }

    private boolean allowed(TntSecurityContext ctx) {
        return ctx == null || ctx.userId() == null
                || limiter.tryAcquireNow("gofp-maps", ctx.userId().toString(), perMinute, Duration.ofMinutes(1));
    }

    private static CodedStatusException tooMany() {
        return new CodedStatusException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", "Trop de recherches de lieux, réessayez dans une minute");
    }

    /** Places proposed while typing (at least 2 characters), nearest first when a position is given. */
    @GetMapping("/autocomplete")
    public Flux<PlaceSuggestion> autocomplete(@RequestParam String prefix,
                                              @RequestParam(required = false) Double lat,
                                              @RequestParam(required = false) Double lon,
                                              @CurrentUser(required = false) TntSecurityContext ctx) {
        return limited(ctx, maps.autocomplete(prefix, lat, lon));
    }

    /** Full-text place search, for when the person validates what they typed (Enter / « voir plus »). */
    @GetMapping("/search")
    public Flux<PlaceSuggestion> search(@RequestParam String query,
                                        @RequestParam(required = false) Double lat,
                                        @RequestParam(required = false) Double lon,
                                        @RequestParam(required = false) String category,
                                        @RequestParam(required = false) Double radiusMeters,
                                        @CurrentUser(required = false) TntSecurityContext ctx) {
        return limited(ctx, maps.search(query, lat, lon, category, radiusMeters));
    }

    /** Places around a position (1 km by default, 20 km at most). */
    @GetMapping("/nearby")
    public Flux<PlaceSuggestion> nearby(@RequestParam double lat, @RequestParam double lon,
                                        @RequestParam(required = false) Double radiusMeters,
                                        @CurrentUser(required = false) TntSecurityContext ctx) {
        return limited(ctx, maps.nearby(lat, lon, radiusMeters));
    }

    /** Position of a typed address or district. */
    @GetMapping("/geocode")
    public Flux<GeocodeMatch> geocode(@RequestParam String query, @CurrentUser(required = false) TntSecurityContext ctx) {
        return limited(ctx, maps.geocode(query));
    }

    /** Address nearest to a point; 204 when nothing is near. */
    @GetMapping("/reverse")
    public Mono<ResponseEntity<ReverseGeocode>> reverse(@RequestParam double lat, @RequestParam double lon,
                                                        @CurrentUser(required = false) TntSecurityContext ctx) {
        return limited(ctx, maps.reverse(lat, lon)).map(ResponseEntity::ok).defaultIfEmpty(ResponseEntity.noContent().build());
    }

    /** Best route: distance, duration and a GeoJSON line to draw; 404 when there is none. */
    @PostMapping("/route")
    public Mono<RouteEstimate> route(@Valid @RequestBody RouteRequest body, @CurrentUser(required = false) TntSecurityContext ctx) {
        List<LatLon> points;
        try {
            points = body.waypoints() == null ? List.of()
                    : body.waypoints().stream().map(p -> new LatLon(p.lat(), p.lon())).toList();
        } catch (IllegalArgumentException e) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage()));
        }
        return limited(ctx, maps.route(points, body.mode()))
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Aucun itinéraire trouvé")));
    }

    /** Map style; its tile addresses are relative to the Core ({@code /api/v1/gofp/maps/tiles/...}). */
    @GetMapping(value = "/style", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<String>> style(@RequestParam(defaultValue = "basemap") String name) {
        return maps.style(name).map(json -> ResponseEntity.ok()
                .contentType(STYLE_TYPE)
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)).cachePrivate())
                .body(json));
    }

    /** One vector tile. */
    @GetMapping("/tiles/{tileSet}/{z}/{x}/{y}")
    public Mono<ResponseEntity<byte[]>> tile(@PathVariable String tileSet, @PathVariable int z,
                                             @PathVariable int x, @PathVariable int y) {
        // Nothing at this position: 204, which the map draws as an empty tile.
        return maps.tile(tileSet, z, x, y).map(t -> t.bytes().length == 0
                ? ResponseEntity.<byte[]>noContent().cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate()).build()
                : ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(t.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .body(t.bytes()));
    }

    public record Point(double lat, double lon) {
    }

    /** {@code mode}: CAR, MOTORCYCLE, BICYCLE, PEDESTRIAN, TRUCK (or driving, moto, bike, foot); CAR by default. */
    public record RouteRequest(List<Point> waypoints, @Size(max = TntInputLimits.SHORT_TEXT) String mode) {
    }
}
