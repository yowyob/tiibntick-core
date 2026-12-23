package com.yowyob.tiibntick.core.linkback.application.service;

import com.github.benmanes.caffeine.cache.AsyncCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import com.yowyob.tiibntick.core.linkback.application.port.out.IMaasGatewayPort;
import com.yowyob.tiibntick.core.linkback.config.LinkMaasProperties;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasCacheScope;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasCall;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasEndpoint;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasReply;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasScope;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Every operation of Yowyob Location &amp; Maps through the Core (D-236, D-237). The Core decides what may be asked: only
 * the operations of the catalogue, only for the scope of the route (user or administrator), only the parameters the
 * operation declares, bodies of bounded size. What MAAS answers is relayed as it is, and streamed.
 *
 * <p><b>Cache (D-237).</b> The answers the catalogue marks cacheable (reference data read with GET) are kept for a few
 * seconds or minutes, so a screen that polls, a tile that every user of a district asks for, or a place opened by
 * ten people costs MAAS one call (the quota is shared by every client). The cache never mixes callers: {@code GLOBAL}
 * data (tiles, styles, terrain) is the same for everybody; {@code TENANT} data is kept per tenant, because MAAS shows a
 * PRIVATE place to its own tenant only. Never kept: anything that is not a plain GET, per-person data (history,
 * positions), moderation, analytics, downloads, an answer that is not 200 or that MAAS marks {@code no-store}/{@code private}, a
 * request that carries {@code Range} or a validator, and an answer over {@value #MAX_ENTRY_BYTES} bytes. Simultaneous
 * identical requests share one call to MAAS.</p>
 */
@Slf4j
@Service
public class MaasGatewayService {

    static final int MAX_BODY_BYTES = 1024 * 1024;
    static final int MAX_PHOTO_BODY_BYTES = 8 * 1024 * 1024;
    static final int MAX_ENTRY_BYTES = 2 * 1024 * 1024;
    private static final int MAX_PARAM_CHARS = 500;
    private static final int MAX_SEGMENT_CHARS = 200;

    private final MaasCatalogue catalogue;
    private final IMaasGatewayPort gateway;
    private final AsyncCache<String, Entry> cache;

    public MaasGatewayService(MaasCatalogue catalogue, IMaasGatewayPort gateway, LinkMaasProperties props) {
        this.catalogue = catalogue;
        this.gateway = gateway;
        this.cache = props.isRelayCacheEnabled() ? Caffeine.newBuilder()
                .maximumWeight((long) props.getRelayCacheMb() * 1024 * 1024)
                .weigher((String k, Entry v) -> v.bytes.length + 256)
                .expireAfter(new Expiry<String, Entry>() {
                    @Override
                    public long expireAfterCreate(String key, Entry v, long now) {
                        return v.storable ? v.ttl.toNanos() : 0L;
                    }

                    @Override
                    public long expireAfterUpdate(String key, Entry v, long now, long remaining) {
                        return remaining;
                    }

                    @Override
                    public long expireAfterRead(String key, Entry v, long now, long remaining) {
                        return remaining;
                    }
                })
                .buildAsync() : null;
    }

    public List<MaasEndpoint> operations(MaasScope scope) {
        return catalogue.of(scope);
    }

    /** Largest body the relay will read for any call, so the web layer can bound what it buffers. */
    public static int bodyLimit() {
        return MAX_PHOTO_BODY_BYTES;
    }

    public Mono<MaasReply> relay(MaasScope scope, String method, List<String> segments, Map<String, List<String>> query,
                                 byte[] body, String contentType, Map<String, String> headers) {
        return Mono.defer(() -> {
            if (segments.isEmpty() || segments.stream().anyMatch(s -> s.length() > MAX_SEGMENT_CHARS)) {
                throw notFound();
            }
            // An administrator operation asked on the user route is "unknown", not "forbidden": nothing to learn from it.
            MaasEndpoint op = catalogue.resolve(method, segments).filter(o -> o.scope() == scope).orElseThrow(MaasGatewayService::notFound);

            Map<String, List<String>> checked = new LinkedHashMap<>();
            query.forEach((name, values) -> {
                if (!op.query().contains(name)) throw bad("Paramètre inconnu pour " + op.id() + " : " + name);
                for (String v : values) {
                    if (v.length() > MAX_PARAM_CHARS) throw bad("Paramètre trop long : " + name);
                    if (v.indexOf('{') >= 0 || v.indexOf('}') >= 0) throw bad("Caractère interdit dans " + name);
                }
                checked.put(name, List.copyOf(values));
            });

            byte[] payload = body == null || body.length == 0 ? null : body;
            if (payload != null) {
                if (!op.body()) throw bad(op.id() + " n'attend pas de corps");
                int max = op.path().endsWith("/photos") ? MAX_PHOTO_BODY_BYTES : MAX_BODY_BYTES;
                if (payload.length > max) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Corps trop volumineux");
            }
            MaasCall call = new MaasCall(op.method(), List.copyOf(segments), checked, payload,
                    payload == null ? null : contentType, headers);
            if (cache == null || !op.cacheable() || !call.headers().isEmpty()) return gateway.exchange(call);
            return cached(op, call);
        });
    }

    // ── cache ─────────────────────────────────────────────────────────────

    /** A kept answer: the whole body, the clock, and whether it may be kept at all. */
    private record Entry(MaasReply head, byte[] bytes, Duration ttl, boolean storable) {
        MaasReply reply() {
            return head.withBody(Flux.just(bytes));
        }
    }

    private Mono<MaasReply> cached(MaasEndpoint op, MaasCall call) {
        return tenant().flatMap(tenant -> {
            if (op.cacheScope() == MaasCacheScope.TENANT && tenant.isEmpty()) return gateway.exchange(call);
            String key = (op.cacheScope() == MaasCacheScope.TENANT ? "T|" + tenant : "G") + "|" + String.join("/", call.segments())
                    + "?" + new TreeMap<>(call.query());
            log.debug("MAAS relay cache key={}", key);
            // The load runs in a future: it must carry the caller's security context (the user's token) with it.
            return Mono.deferContextual(ctx -> Mono.fromFuture(
                    cache.get(key, (k, executor) -> load(op, call).contextWrite(ctx).toFuture()))).map(Entry::reply);
        });
    }

    private Mono<Entry> load(MaasEndpoint op, MaasCall call) {
        Duration ttl = Duration.ofSeconds(op.cacheTtlSeconds());
        return gateway.exchange(call).flatMap(reply -> reply.body()
                .reduce(new ByteArrayOutputStream(), (out, chunk) -> {
                    out.writeBytes(chunk);
                    return out;
                })
                .map(ByteArrayOutputStream::toByteArray)
                .defaultIfEmpty(new byte[0])
                .map(bytes -> {
                    String cc = reply.cacheControl() == null ? "" : reply.cacheControl().toLowerCase(Locale.ROOT);
                    boolean ok = reply.status() == 200 && bytes.length <= MAX_ENTRY_BYTES
                            && !cc.contains("no-store") && !cc.contains("private");
                    // What the browser may keep: reference data that is the same for everybody, for as long as the Core does.
                    String hint = ok && op.cacheScope() == MaasCacheScope.GLOBAL ? "private, max-age=" + ttl.toSeconds() : "no-store";
                    return new Entry(reply.withCacheControl(hint), bytes, ttl, ok);
                }));
    }

    /** The tenant of the caller's token, empty when it carries none (then nothing tenant-scoped is shared). */
    private static Mono<String> tenant() {
        return ReactiveSecurityContextHolder.getContext()
                .map(c -> c.getAuthentication())
                .map(a -> a instanceof JwtAuthenticationToken jwt ? String.valueOf(jwt.getToken().getClaimAsString("tid")) : "")
                .map(t -> "null".equals(t) ? "" : t)
                .defaultIfEmpty("");
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Opération cartographique inconnue");
    }

    private static ResponseStatusException bad(String m) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, m);
    }
}
