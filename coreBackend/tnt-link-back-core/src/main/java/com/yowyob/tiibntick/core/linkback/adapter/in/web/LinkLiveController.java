package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.realtime.application.port.out.ISseEmitter;
import com.yowyob.tiibntick.core.realtime.domain.model.BroadcastTopic;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Live map stream of the Link network: what changes on the tiles the caller is looking at.
 *
 * <p>A browser cannot open the realtime STOMP socket (no way to send the Kernel token or the platform key on a
 * WebSocket handshake) and holds no token anyway: the Link BFF opens this stream server-side, with the platform
 * client and the person's token, and relays it to the browser. Events come from the same tile channels the STOMP
 * engine publishes on ({@code /topic/link/tile/{geohash}}), so nothing is published twice. Only events of the caller's
 * own tenant are forwarded; what each event carries was already filtered for "someone other than the owner" when it
 * was published (a person who does not share their position produces no event).</p>
 *
 * <p>Three kinds of events: {@code node} and {@code alert} (something appeared or moved), {@code removed} (a sanction took
 * a node or an alert off the map: {@code kind} is {@code NODE_REMOVED} or {@code ALERT_REMOVED}, with the node or alert id
 * and its type) and {@code restored} (the sanction was lifted). An owner never receives the removal of their own things.</p>
 *
 * @author MANFOUO Braun
 */
@Slf4j
@Tag(name = "Link Live", description = "Live updates of the Link map (server-sent events)")
@RestController
@RequestMapping("/api/v1/platform/link/live")
@SecurityRequirement(name = "bearerAuth")
public class LinkLiveController {

    /** Geohash alphabet (no a, i, l, o). */
    private static final Pattern GEOHASH = Pattern.compile("^[0-9b-hjkmnp-z]{1,9}$");
    static final int MAX_TILES = 24;
    static final Duration HEARTBEAT = Duration.ofSeconds(15);

    private final ISseEmitter sseEmitter;
    private final ObjectMapper objectMapper;

    public LinkLiveController(ISseEmitter sseEmitter, ObjectMapper objectMapper) {
        this.sseEmitter = sseEmitter;
        this.objectMapper = objectMapper;
    }

    @Operation(summary = "Follow the live changes (node moves, alerts) of the given geohash tiles")
    @GetMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @PreAuthorize("isAuthenticated()")
    public Flux<ServerSentEvent<String>> live(
            @RequestParam("tiles") String tiles,
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        Set<String> wanted = parseTiles(tiles);
        String tenant = currentUser.tenantId().toString();
        String caller = LinkCaller.actorId(currentUser).toString();

        Flux<ServerSentEvent<String>> events = Flux.fromIterable(wanted)
                .flatMap(tile -> sseEmitter.subscribe(BroadcastTopic.forTile(tile)))
                .flatMap(json -> toEvent(json, tenant, caller));
        Flux<ServerSentEvent<String>> heartbeat = Flux.interval(HEARTBEAT)
                .map(i -> ServerSentEvent.<String>builder().event("heartbeat").data("ping").build());
        return Flux.merge(events, heartbeat);
    }

    /** At most {@value #MAX_TILES} valid geohash tiles; anything else is a client error, never silently dropped. */
    static Set<String> parseTiles(String raw) {
        Set<String> out = new LinkedHashSet<>();
        for (String part : List.of(raw == null ? new String[0] : raw.split(","))) {
            String tile = part.trim().toLowerCase();
            if (tile.isEmpty()) continue;
            if (!GEOHASH.matcher(tile).matches()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid geohash tile: " + tile);
            }
            out.add(tile);
        }
        if (out.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one tile is required");
        }
        if (out.size() > MAX_TILES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At most " + MAX_TILES + " tiles at once");
        }
        return out;
    }

    private reactor.core.publisher.Mono<ServerSentEvent<String>> toEvent(String json, String tenant, String caller) {
        try {
            JsonNode node = objectMapper.readTree(json);
            JsonNode eventTenant = node.get("tenantId");
            if (eventTenant == null || !tenant.equals(eventTenant.asText())) {
                return reactor.core.publisher.Mono.empty();
            }
            JsonNode kind = node.get("kind");
            if (kind != null) {
                // A sanction took something off the map, or gave it back (D-320): "removed" / "restored". The person it
                // belongs to is never told: it is still on their own map.
                JsonNode owner = node.get("ownerId");
                if (owner != null && caller.equals(owner.asText())) {
                    return reactor.core.publisher.Mono.empty();
                }
                String text = kind.asText();
                String name = text.endsWith("_REMOVED") ? "removed" : text.endsWith("_RESTORED") ? "restored" : null;
                if (name == null) {
                    return reactor.core.publisher.Mono.empty();
                }
                // The owner served only to filter: it is not sent on (an alert's reporter is not public).
                ((com.fasterxml.jackson.databind.node.ObjectNode) node).remove("ownerId");
                return reactor.core.publisher.Mono.just(ServerSentEvent.<String>builder().event(name).data(node.toString()).build());
            }
            String name = node.has("nodeId") ? "node" : "alert";
            return reactor.core.publisher.Mono.just(ServerSentEvent.<String>builder().event(name).data(json).build());
        } catch (Exception e) {
            log.debug("Ignoring an unreadable live event: {}", e.getMessage());
            return reactor.core.publisher.Mono.empty();
        }
    }
}
