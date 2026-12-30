package com.yowyob.tiibntick.core.linkback.adapter.out.maas;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.linkback.application.port.out.IMaasGatewayPort;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasCall;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasReply;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Any operation of Yowyob Location &amp; Maps (D-236), with the Kernel token of the user being served; the Kernel client
 * credentials are the default headers of {@code linkMaasWebClient} (D-234). Path segments and parameter values are
 * encoded as values, never read as URI templates, so what a caller types cannot change the address called.
 *
 * <p><b>Streaming (D-237).</b> A successful answer is handed on chunk by chunk as MAAS sends it: an offline package of
 * any size crosses the Core without being held in memory, and a download can be resumed ({@code Range}) or revalidated
 * ({@code If-None-Match}). The connection is released when the caller has read the last chunk or cancelled.</p>
 *
 * <p>Answers that are not successes: 401 and 403 keep the wording the frontends already recognise
 * ({@code Service cartographique : CODE}); 400, 404, 409, 410, 413, 415, 422 and 429 are relayed with their MAAS body;
 * the rest becomes 502, an unreachable MAAS 503.</p>
 */
@Slf4j
@Component
public class MaasGatewayAdapter implements IMaasGatewayPort {

    private static final Set<Integer> RELAYED = Set.of(400, 404, 409, 410, 413, 415, 422, 429);
    /** Response headers handed to the caller: what a download or a revalidation needs, nothing else of MAAS. */
    private static final List<String> KEPT = List.of(HttpHeaders.ETAG, HttpHeaders.LAST_MODIFIED, HttpHeaders.CONTENT_RANGE,
            HttpHeaders.ACCEPT_RANGES, HttpHeaders.CONTENT_DISPOSITION);

    private final WebClient maas;
    private final ObjectMapper mapper;

    public MaasGatewayAdapter(@Qualifier("linkMaasWebClient") WebClient maas, ObjectMapper mapper) {
        this.maas = maas;
        this.mapper = mapper;
    }

    @Override
    public Mono<MaasReply> exchange(MaasCall call) {
        return bearer().flatMap(token -> {
            Map<String, Object> vars = new HashMap<>();
            WebClient.RequestBodySpec spec = maas.method(HttpMethod.valueOf(call.method())).uri(b -> {
                for (int i = 0; i < call.segments().size(); i++) {
                    vars.put("s" + i, call.segments().get(i));
                    b.pathSegment("{s" + i + "}");
                }
                int[] n = {0};
                call.query().forEach((name, values) -> values.forEach(v -> {
                    String key = "q" + n[0]++;
                    vars.put(key, v);
                    b.queryParam(name, "{" + key + "}");
                }));
                return b.build(vars);
            }).headers(h -> {
                if (!token.isBlank()) h.setBearerAuth(token); // D-398: empty = token too large for MAAS, credentials only
                call.headers().forEach(h::set);
                // A byte range is of the stored file, not of its gzip form.
                if (call.headers().containsKey(HttpHeaders.RANGE)) h.set(HttpHeaders.ACCEPT_ENCODING, "identity");
            }).accept(MediaType.ALL);

            WebClient.RequestHeadersSpec<?> request = spec;
            if (call.body() != null) {
                spec.contentType(call.contentType() == null ? MediaType.APPLICATION_JSON : MediaType.parseMediaType(call.contentType()));
                request = spec.bodyValue(call.body());
            }
            return request.retrieve()
                    .onStatus(HttpStatusCode::isError, this::failure)
                    .toEntityFlux(DataBuffer.class)
                    .map(MaasGatewayAdapter::stream);
        }).onErrorResume(Answer.class, a -> Mono.just(a.reply))
                .onErrorMap(WebClientRequestException.class,
                        e -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service cartographique injoignable", e));
    }

    /** The body stays a live stream: every buffer is copied out and released as it passes. */
    private static MaasReply stream(ResponseEntity<Flux<DataBuffer>> entity) {
        HttpHeaders h = entity.getHeaders();
        Map<String, String> kept = new LinkedHashMap<>();
        for (String name : KEPT) {
            String v = h.getFirst(name);
            if (v != null) kept.put(name, v);
        }
        Flux<byte[]> body = entity.getBody() == null ? Flux.empty() : entity.getBody().map(buffer -> {
            byte[] bytes = new byte[buffer.readableByteCount()];
            buffer.read(bytes);
            DataBufferUtils.release(buffer);
            return bytes;
        });
        return new MaasReply(entity.getStatusCode().value(), h.getContentType() == null ? null : h.getContentType().toString(),
                h.getCacheControl(), kept, body);
    }

    /** A MAAS answer carried as an error signal out of {@code onStatus}, then turned back into a reply. */
    private static final class Answer extends RuntimeException {
        private final transient MaasReply reply;

        Answer(MaasReply reply) {
            super(null, null, false, false);
            this.reply = reply;
        }
    }

    private Mono<Throwable> failure(ClientResponse response) {
        int status = response.statusCode().value();
        return response.bodyToMono(String.class).defaultIfEmpty("").map(text -> {
            String code = null;
            String correlation = null;
            try {
                JsonNode n = mapper.readTree(text);
                code = n.path("errorCode").asText(null);
                correlation = n.path("correlationId").asText(null);
            } catch (Exception ignored) {
                // not an error envelope: the status alone is kept
            }
            log.warn("MAAS answered {} ({}), correlationId={}", status, code, correlation);
            if (RELAYED.contains(status)) {
                return (Throwable) new Answer(new MaasReply(status, MediaType.APPLICATION_JSON_VALUE, "no-store", Map.of(),
                        Flux.just(text.getBytes(StandardCharsets.UTF_8))));
            }
            HttpStatus mapped = status == 401 ? HttpStatus.UNAUTHORIZED : status == 403 ? HttpStatus.FORBIDDEN : HttpStatus.BAD_GATEWAY;
            return new ResponseStatusException(mapped, "Service cartographique : "
                    + (code != null ? code : status == 431
                    ? "HTTP 431 (jeton de connexion trop volumineux pour le service cartographique)" : "HTTP " + status) + (correlation != null ? " (réf. " + correlation + ")" : ""));
        });
    }

    private static Mono<String> bearer() {
        return ReactiveSecurityContextHolder.getContext()
                .map(c -> c.getAuthentication())
                .filter(Authentication::isAuthenticated)
                .map(a -> a instanceof JwtAuthenticationToken jwt ? jwt.getToken().getTokenValue() : "")
                .filter(t -> !t.isBlank())
                // D-398: MAAS cuts any header block above ~7.6 KB (431) and authenticates by the client credentials
                .map(t -> t.length() > 6000 ? "" : t)
                .switchIfEmpty(Mono.error(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Connexion requise pour utiliser la carte")));
    }
}
