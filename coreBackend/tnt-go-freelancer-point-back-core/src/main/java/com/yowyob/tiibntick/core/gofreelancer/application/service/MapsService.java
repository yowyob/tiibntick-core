package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.github.benmanes.caffeine.cache.AsyncCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IMapsPort;
import com.yowyob.tiibntick.core.gofreelancer.config.GofpMapsProperties;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.GeocodeMatch;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.LatLon;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.MapTile;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.PlaceSuggestion;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.ReverseGeocode;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.RouteEstimate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Map features for the Go and POINT frontends (D-226): validates what the browser sends, spares the shared MAAS quota
 * of {@code tibntick-backend} with caches, and rewrites the style so that tiles come back through the Core.
 *
 * <p>The caches hold map data only (tiles, suggestions, routes between coordinates), never anything tied to a user.
 * A cached computation is started with the Reactor context of the first caller, so MAAS is called with that caller's
 * token.</p>
 */
@Service
public class MapsService {

    /** Where the Core serves the tiles; the frontend puts the Core's address in front. */
    public static final String TILE_PATH = "/api/v1/gofp/maps/tiles/";

    private static final String MAAS_TILE_PREFIX = "(https?://[^\"/]+)?/maas-api/v1/tiles/tilesets/";
    private static final int MAX_QUERY = 120;
    private static final int MAX_WAYPOINTS = 25;
    private static final int MAX_ZOOM = 22;
    private static final int MAX_SUGGESTIONS = 10;

    /** The frontends' vocabulary and MAAS's. */
    private static final Map<String, String> MODES = Map.ofEntries(
            Map.entry("CAR", "CAR"), Map.entry("DRIVING", "CAR"),
            Map.entry("MOTORCYCLE", "MOTORCYCLE"), Map.entry("MOTO", "MOTORCYCLE"),
            Map.entry("BICYCLE", "BICYCLE"), Map.entry("BIKE", "BICYCLE"), Map.entry("CYCLING", "BICYCLE"),
            Map.entry("PEDESTRIAN", "PEDESTRIAN"), Map.entry("FOOT", "PEDESTRIAN"), Map.entry("WALKING", "PEDESTRIAN"),
            Map.entry("TRUCK", "TRUCK"));

    /** MAAS mode for a transport method named by a frontend (car when absent or unknown). */
    public static String modeOrDefault(String transportMethod) {
        if (transportMethod == null || transportMethod.isBlank()) return "CAR";
        String m = MODES.get(transportMethod.trim().toUpperCase(Locale.ROOT));
        return m != null ? m : "CAR";
    }

    private final IMapsPort maps;
    private final GofpMapsProperties props;
    private final AsyncCache<String, MapTile> tiles;
    private final AsyncCache<String, String> styles;
    private final AsyncCache<String, List<PlaceSuggestion>> suggestions;
    private final AsyncCache<String, List<GeocodeMatch>> geocodes;
    private final AsyncCache<String, RouteEstimate> routes;

    public MapsService(IMapsPort maps, GofpMapsProperties props) {
        this.maps = maps;
        this.props = props;
        this.tiles = Caffeine.newBuilder()
                .maximumWeight((long) props.getTileCacheMb() * 1024 * 1024)
                .weigher((String k, MapTile v) -> v.bytes().length + 64)
                .expireAfterWrite(Duration.ofMinutes(props.getTileCacheMinutes())).buildAsync();
        this.styles = Caffeine.newBuilder().maximumSize(16)
                .expireAfterWrite(Duration.ofMinutes(props.getStyleCacheMinutes())).buildAsync();
        this.suggestions = Caffeine.newBuilder().maximumSize(5_000).expireAfterWrite(Duration.ofSeconds(60)).buildAsync();
        this.geocodes = Caffeine.newBuilder().maximumSize(5_000).expireAfterWrite(Duration.ofMinutes(10)).buildAsync();
        this.routes = Caffeine.newBuilder().maximumSize(2_000).expireAfterWrite(Duration.ofMinutes(10)).buildAsync();
    }

    public Flux<PlaceSuggestion> autocomplete(String prefix, Double lat, Double lon) {
        return Flux.defer(() -> autocompleteChecked(prefix, lat, lon));
    }

    private Flux<PlaceSuggestion> autocompleteChecked(String prefix, Double lat, Double lon) {
        String q = text(prefix, 2);
        LatLon near = optionalPoint(lat, lon);
        String key = q.toLowerCase(Locale.ROOT) + "|" + (near == null ? "" : round(near.lat(), 2) + "," + round(near.lon(), 2));
        return cached(suggestions, key, () -> maps.autocomplete(q, lat, lon).take(MAX_SUGGESTIONS).collectList())
                .flatMapMany(Flux::fromIterable);
    }

    public Flux<GeocodeMatch> geocode(String query) {
        return Flux.defer(() -> geocodeChecked(query));
    }

    private Flux<GeocodeMatch> geocodeChecked(String query) {
        String q = text(query, 2);
        return cached(geocodes, q.toLowerCase(Locale.ROOT), () -> maps.geocode(q).take(MAX_SUGGESTIONS).collectList())
                .flatMapMany(Flux::fromIterable);
    }

    public Mono<ReverseGeocode> reverse(double lat, double lon) {
        return Mono.defer(() -> {
            LatLon p = point(lat, lon);
            return maps.reverse(p.lat(), p.lon());
        });
    }

    /** Best route between 2 to 25 waypoints; empty when MAAS has none. */
    public Mono<RouteEstimate> route(List<LatLon> waypoints, String mode) {
        if (waypoints == null || waypoints.size() < 2 || waypoints.size() > MAX_WAYPOINTS) {
            return Mono.error(bad("Un itinéraire demande entre 2 et " + MAX_WAYPOINTS + " points"));
        }
        String m = mode == null || mode.isBlank() ? "CAR" : MODES.get(mode.trim().toUpperCase(Locale.ROOT));
        if (m == null) return Mono.error(bad("Mode de transport inconnu : " + mode));
        StringBuilder key = new StringBuilder(m);
        for (LatLon p : waypoints) key.append('|').append(round(p.lat(), 5)).append(',').append(round(p.lon(), 5));
        return cachedNullable(routes, key.toString(), () -> maps.route(waypoints, m));
    }

    /** The style with its tile addresses pointing at {@link #TILE_PATH}; the frontend prefixes the Core's address. */
    public Mono<String> style(String name) {
        String n = name == null || name.isBlank() ? "basemap" : name.trim();
        if (!props.getStyles().contains(n)) return Mono.error(notFound("Style inconnu : " + n));
        return cached(styles, n, () -> maps.style(n).map(MapsService::rewriteTiles));
    }

    public Mono<MapTile> tile(String tileSetId, int z, int x, int y) {
        if (tileSetId == null || !props.getTileSets().contains(tileSetId)) {
            return Mono.error(notFound("Jeu de tuiles inconnu : " + tileSetId));
        }
        if (z < 0 || z > MAX_ZOOM || x < 0 || y < 0 || x >= (1L << z) || y >= (1L << z)) {
            return Mono.error(bad("Tuile hors de la carte : " + z + "/" + x + "/" + y));
        }
        return cached(tiles, tileSetId + "/" + z + "/" + x + "/" + y, () -> maps.tile(tileSetId, z, x, y));
    }

    // ── helpers ───────────────────────────────────────────────────────────

    static String rewriteTiles(String styleJson) {
        return styleJson.replaceAll(MAAS_TILE_PREFIX, TILE_PATH);
    }

    private <T> Mono<T> cached(AsyncCache<String, T> cache, String key, Supplier<Mono<T>> load) {
        return Mono.deferContextual(ctx -> Mono.fromFuture(
                cache.get(key, (k, e) -> load.get().contextWrite(ctx).toFuture())));
    }

    /** Like {@link #cached} for an answer that can be empty: an empty result is not kept. */
    private <T> Mono<T> cachedNullable(AsyncCache<String, T> cache, String key, Supplier<Mono<T>> load) {
        return cached(cache, key, load);
    }

    private static String text(String s, int min) {
        String t = s == null ? "" : s.trim();
        if (t.length() < min) throw bad("Saisir au moins " + min + " caractères");
        if (t.length() > MAX_QUERY) throw bad("Texte trop long (" + MAX_QUERY + " caractères au plus)");
        return t;
    }

    private static LatLon optionalPoint(Double lat, Double lon) {
        return lat == null || lon == null ? null : point(lat, lon);
    }

    private static LatLon point(double lat, double lon) {
        try {
            return new LatLon(lat, lon);
        } catch (IllegalArgumentException e) {
            throw bad(e.getMessage());
        }
    }

    private static double round(double v, int digits) {
        double f = Math.pow(10, digits);
        return Math.round(v * f) / f;
    }

    private static ResponseStatusException bad(String m) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, m);
    }

    private static ResponseStatusException notFound(String m) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, m);
    }
}
