package com.yowyob.tiibntick.core.gofreelancer.adapter.out.maps;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IMapsPort;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.GeocodeMatch;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.LatLon;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.MapTile;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.PlaceSuggestion;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.ReverseGeocode;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.RouteEstimate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Yowyob Location &amp; Maps Platform (MAAS) over {@link WebClient} (D-226). Every request carries the Kernel token of
 * the user being served, read from the security context; there is no fallback to a service account.
 *
 * <p>MAAS errors become the Core's: 401/403/404/409/429 keep their status (the 403 is the sign that
 * {@code tibntick-backend} lacks a permission, the 429 that the shared quota is spent), anything else is a 502, a
 * network failure a 503. The MAAS {@code correlationId} is kept in the message and the token never is.</p>
 */
@Slf4j
@Component
public class MaasMapsAdapter implements IMapsPort {

    /** Longest Kernel token forwarded to MAAS (its header limit is about 7.6 KB, the credential headers come on top). */
    static final int MAX_FORWARDED_TOKEN_CHARS = 6000;

    private static final MediaType VECTOR_TILE = MediaType.parseMediaType("application/vnd.mapbox-vector-tile");

    private final WebClient maas;
    private final ObjectMapper mapper;

    public MaasMapsAdapter(@Qualifier("maasWebClient") WebClient maas, ObjectMapper mapper) {
        this.maas = maas;
        this.mapper = mapper;
    }

    // ── port ──────────────────────────────────────────────────────────────

    @Override
    public Flux<PlaceSuggestion> autocomplete(String prefix, Double lat, Double lon) {
        return json(token -> maas.get().uri(b -> {
            b.path("/places/autocomplete").queryParam("prefix", prefix);
            if (lat != null && lon != null) b.queryParam("lat", lat).queryParam("lon", lon);
            return b.build();
        }).headers(h -> withBearer(h, token)).accept(MediaType.APPLICATION_JSON))
                .flatMapMany(Flux::fromIterable)
                .map(n -> new PlaceSuggestion(text(n, "label"), text(n, "ref"),
                        number(n.path("location"), "lat"), number(n.path("location"), "lon"),
                        text(n, "category"), text(n, "address")));
    }

    @Override
    public Flux<PlaceSuggestion> search(String query, Double lat, Double lon, String category, Double radiusMeters) {
        return json(token -> maas.get().uri(b -> {
            b.path("/places/search").queryParam("query", query);
            if (lat != null && lon != null) b.queryParam("lat", lat).queryParam("lon", lon);
            if (category != null) b.queryParam("category", category);
            if (radiusMeters != null) b.queryParam("radiusMeters", radiusMeters);
            return b.build();
        }).headers(h -> withBearer(h, token)).accept(MediaType.APPLICATION_JSON))
                .flatMapMany(Flux::fromIterable)
                .map(n -> new PlaceSuggestion(text(n, "label"), text(n, "ref"),
                        number(n.path("location"), "lat"), number(n.path("location"), "lon"),
                        text(n, "category"), text(n, "address")));
    }

    @Override
    public Flux<PlaceSuggestion> nearby(double lat, double lon, double radiusMeters) {
        return json(token -> maas.get().uri(b -> b.path("/places/nearby").queryParam("lat", lat)
                .queryParam("lon", lon).queryParam("radiusMeters", radiusMeters).build())
                .headers(h -> withBearer(h, token)).accept(MediaType.APPLICATION_JSON))
                .flatMapMany(Flux::fromIterable)
                // `places/nearby` answers Place { id: { value }, name, category, location } (no label, no address).
                .map(n -> new PlaceSuggestion(text(n, "name"), text(n.path("id"), "value"),
                        number(n.path("location"), "lat"), number(n.path("location"), "lon"),
                        text(n, "category"), null));
    }

    @Override
    public Flux<GeocodeMatch> geocode(String query) {
        return json(token -> maas.get().uri(b -> b.path("/geocode/forward").queryParam("query", query).build())
                .headers(h -> withBearer(h, token)).accept(MediaType.APPLICATION_JSON))
                .flatMapMany(Flux::fromIterable)
                .filter(n -> n.path("location").hasNonNull("lat") && n.path("location").hasNonNull("lon"))
                .map(n -> new GeocodeMatch(text(n, "matchedAddress"), n.path("location").path("lat").asDouble(),
                        n.path("location").path("lon").asDouble(), number(n, "confidence")));
    }

    @Override
    public Mono<ReverseGeocode> reverse(double lat, double lon) {
        return json(token -> maas.get().uri(b -> b.path("/geocode/reverse").queryParam("lat", lat)
                        .queryParam("lon", lon).build())
                .headers(h -> withBearer(h, token)).accept(MediaType.APPLICATION_JSON))
                .onErrorResume(e -> isStatus(e, HttpStatus.NOT_FOUND), e -> Mono.empty())
                .flatMap(list -> list.isEmpty() ? Mono.<JsonNode>empty() : Mono.just(list.get(0)))
                .filter(n -> n.hasNonNull("nearestAddress"))
                .map(n -> new ReverseGeocode(text(n, "nearestAddress"),
                        n.path("location").path("lat").asDouble(lat), n.path("location").path("lon").asDouble(lon),
                        number(n, "distanceMeters")));
    }

    @Override
    public Mono<RouteEstimate> route(List<LatLon> waypoints, String mode) {
        List<Map<String, Double>> points = new ArrayList<>();
        for (LatLon p : waypoints) points.add(Map.of("lat", p.lat(), "lon", p.lon()));
        Map<String, Object> body = Map.of("waypoints", points, "mode", mode);
        return bearer().flatMap(token -> maas.post().uri("/routing/route").headers(h -> withBearer(h, token))
                        .contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON).bodyValue(body)
                        .retrieve().onStatus(HttpStatusCode::isError, this::toError).bodyToMono(String.class))
                .onErrorMap(WebClientRequestException.class, MaasMapsAdapter::unreachable)
                .flatMap(this::parse)
                .flatMap(n -> Mono.justOrEmpty(firstRoute(n)));
    }

    @Override
    public Mono<String> style(String name) {
        return bearer().flatMap(token -> maas.get().uri(b -> b.path("/tiles/styles/by-name/{name}").build(name))
                        .headers(h -> withBearer(h, token)).accept(MediaType.APPLICATION_JSON)
                        .retrieve().onStatus(HttpStatusCode::isError, this::toError).bodyToMono(String.class))
                .onErrorMap(WebClientRequestException.class, MaasMapsAdapter::unreachable)
                .flatMap(this::parse)
                .flatMap(n -> Mono.justOrEmpty(n.hasNonNull("styleJson") ? n.get("styleJson").asText() : null));
    }

    @Override
    public Mono<MapTile> tile(String tileSetId, int z, int x, int y) {
        return bearer().flatMap(token -> maas.get()
                        .uri(b -> b.path("/tiles/tilesets/{id}/{z}/{x}/{y}").build(tileSetId, z, x, y))
                        .headers(h -> withBearer(h, token)).accept(MediaType.ALL)
                        .retrieve().onStatus(HttpStatusCode::isError, this::toError).toEntity(byte[].class))
                .onErrorMap(WebClientRequestException.class, MaasMapsAdapter::unreachable)
                // No tile at this position (outside the loaded area): MAAS answers 404 with its own error envelope.
                // That is an empty tile, not a failure; a bare 404 (proxy page, service not deployed) stays an error.
                .onErrorResume(ResponseStatusException.class, e -> e.getStatusCode().value() == 404
                                && e.getReason() != null && !e.getReason().contains("HTTP 404")
                        ? Mono.just(ResponseEntity.ok().<byte[]>body(new byte[0])) : Mono.error(e))
                .map(e -> new MapTile(e.getBody() == null ? new byte[0] : e.getBody(),
                        e.getHeaders().getContentType() == null ? VECTOR_TILE.toString()
                                : e.getHeaders().getContentType().toString()));
    }

    // ── helpers ───────────────────────────────────────────────────────────

    /** The Kernel token of the user being served; 401, and no call to MAAS, when there is none. */
    private static Mono<String> bearer() {
        return ReactiveSecurityContextHolder.getContext()
                .map(c -> c.getAuthentication())
                .filter(Authentication::isAuthenticated)
                .map(MaasMapsAdapter::tokenValue)
                .filter(t -> !t.isBlank())
                // D-398: MAAS cuts any header block above ~7.6 KB (431) and authenticates by the client credentials, not by
                // this token: a token of a tenant owner (278 permissions, ~10 KB) is not forwarded, the caller is still
                // authenticated here.
                .map(t -> t.length() > MAX_FORWARDED_TOKEN_CHARS ? "" : t)
                .switchIfEmpty(Mono.error(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Connexion requise pour utiliser la carte")));
    }

    /** The text of the Kernel token behind the signed-in user (same reading as the Kernel bridge). */
    private static String tokenValue(Authentication authentication) {
        return authentication instanceof JwtAuthenticationToken jwt ? jwt.getToken().getTokenValue() : "";
    }

    /** GET returning a JSON array or object, flattened to a list of nodes. */
    private Mono<List<JsonNode>> json(java.util.function.Function<String, WebClient.RequestHeadersSpec<?>> request) {
        return bearer().flatMap(token -> request.apply(token).retrieve()
                        .onStatus(HttpStatusCode::isError, this::toError).bodyToMono(String.class))
                .onErrorMap(WebClientRequestException.class, MaasMapsAdapter::unreachable)
                .flatMap(this::parse)
                .map(n -> {
                    List<JsonNode> out = new ArrayList<>();
                    if (n == null || n.isNull()) return out;
                    if (n.isArray()) n.forEach(out::add); else out.add(n);
                    return out;
                })
                .defaultIfEmpty(List.of());
    }

    /** Parses an answer with the Jackson 2 mapper (the codecs of Spring 7 speak Jackson 3); blank gives nothing. */
    private Mono<JsonNode> parse(String body) {
        if (body == null || body.isBlank()) return Mono.empty();
        try {
            return Mono.just(mapper.readTree(body));
        } catch (Exception e) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Réponse illisible du service cartographique", e));
        }
    }

    private RouteEstimate firstRoute(JsonNode proposal) {
        JsonNode routes = proposal == null ? null : proposal.get("routes");
        if (routes == null || !routes.isArray() || routes.isEmpty()) return null;
        JsonNode best = routes.get(0);
        if (!best.hasNonNull("distanceMeters")) return null;
        long seconds = 0;
        try {
            if (best.hasNonNull("duration")) seconds = Math.round(Duration.parse(best.get("duration").asText()).toMillis() / 1000.0);
        } catch (RuntimeException e) {
            log.warn("MAAS route: unreadable duration '{}'", best.get("duration"));
        }
        JsonNode geometry = null;
        JsonNode raw = best.get("encodedGeometry");
        if (raw != null && raw.isTextual()) {
            try {
                geometry = mapper.readTree(raw.asText());
            } catch (Exception e) {
                log.warn("MAAS route: geometry is not GeoJSON, drawing is left to the caller");
            }
        }
        return new RouteEstimate(best.get("distanceMeters").asDouble(), seconds, geometry);
    }

    private Mono<Throwable> toError(ClientResponse response) {
        return response.bodyToMono(String.class).defaultIfEmpty("").map(body -> {
            String code = null;
            String correlation = null;
            try {
                JsonNode n = mapper.readTree(body);
                code = n.path("errorCode").asText(null);
                correlation = n.path("correlationId").asText(null);
            } catch (Exception ignored) {
                // not an error envelope: the status alone is kept
            }
            int raw = response.statusCode().value();
            HttpStatus status = switch (raw) {
                case 400 -> HttpStatus.BAD_REQUEST;
                case 401 -> HttpStatus.UNAUTHORIZED;
                case 403 -> HttpStatus.FORBIDDEN;
                case 404 -> HttpStatus.NOT_FOUND;
                case 409 -> HttpStatus.CONFLICT;
                case 429 -> HttpStatus.TOO_MANY_REQUESTS;
                default -> HttpStatus.BAD_GATEWAY;
            };
            log.warn("MAAS answered {} ({}), correlationId={}", raw, code, correlation);
            return (Throwable) new ResponseStatusException(status, "Service cartographique : "
                    + (code != null ? code : describe(raw)) + (correlation != null ? " (réf. " + correlation + ")" : ""));
        });
    }

    /** 431: the Kernel token of an organization owner outgrows MAAS\' header limit (about 7.5 KB); say so plainly. */
    private static String describe(int status) {
        return status == 431 ? "HTTP 431 (jeton de connexion trop volumineux pour le service cartographique)" : "HTTP " + status;
    }

    /** The user's Kernel token, when it fits MAAS's header limit; empty means: send the client credentials only. */
    private static void withBearer(org.springframework.http.HttpHeaders headers, String token) {
        if (token != null && !token.isBlank()) headers.setBearerAuth(token);
    }

    private static Throwable unreachable(WebClientRequestException e) {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service cartographique injoignable", e);
    }

    private static boolean isStatus(Throwable e, HttpStatus status) {
        return e instanceof ResponseStatusException r && r.getStatusCode().value() == status.value();
    }

    private static String text(JsonNode n, String field) {
        return n.hasNonNull(field) ? n.get(field).asText() : null;
    }

    private static Double number(JsonNode n, String field) {
        return n != null && n.hasNonNull(field) && n.get(field).isNumber() ? n.get(field).asDouble() : null;
    }
}
