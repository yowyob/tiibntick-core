package com.yowyob.tiibntick.core.linkback.application.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.linkback.adapter.out.maas.MaasGatewayAdapter;
import com.yowyob.tiibntick.core.linkback.config.LinkMaasConfig;
import com.yowyob.tiibntick.core.linkback.config.LinkMaasProperties;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasReply;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasScope;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Yowyob Location & Maps relay (D-236)")
class MaasGatewayTest {

    private MockWebServer maas;
    private MaasGatewayService service;

    @BeforeEach
    void start() throws IOException {
        maas = new MockWebServer();
        maas.start();
        LinkMaasProperties props = new LinkMaasProperties();
        props.setBaseUrl(maas.url("/maas-api/v1").toString().replaceAll("/$", ""));
        props.setClientId("client-x");
        props.setApiKey("key-y");
        service = serviceWith(props);
    }

    private MaasGatewayService serviceWith(LinkMaasProperties props) {
        return new MaasGatewayService(new MaasCatalogue(),
                new MaasGatewayAdapter(new LinkMaasConfig().linkMaasWebClient(props), new ObjectMapper()), props);
    }

    private LinkMaasProperties props() {
        LinkMaasProperties props = new LinkMaasProperties();
        props.setBaseUrl(maas.url("/maas-api/v1").toString().replaceAll("/$", ""));
        props.setClientId("client-x");
        props.setApiKey("key-y");
        return props;
    }

    @AfterEach
    void stop() throws IOException {
        maas.shutdown();
    }

    private static <T> Mono<T> asUser(Mono<T> pipeline, String token) {
        return asUser(pipeline, token, "tenant-a");
    }

    private static <T> Mono<T> asUser(Mono<T> pipeline, String token, String tenant) {
        Jwt.Builder b = Jwt.withTokenValue(token).header("alg", "none").subject("u")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600));
        if (tenant != null) b.claim("tid", tenant);
        Jwt jwt = b.build();
        return pipeline.contextWrite(ReactiveSecurityContextHolder.withAuthentication(new JwtAuthenticationToken(jwt, List.of())));
    }

    private static MockResponse json(String body) {
        return new MockResponse().setHeader("Content-Type", "application/json").setBody(body);
    }

    private Mono<String> relay(MaasScope scope, String method, List<String> segments, Map<String, List<String>> query, String body) {
        return relay(service, scope, method, segments, query, body, Map.of());
    }

    private Mono<String> relay(MaasGatewayService service, MaasScope scope, String method, List<String> segments,
                               Map<String, List<String>> query, String body, Map<String, String> headers) {
        return service.relay(scope, method, segments, query, body == null ? null : body.getBytes(StandardCharsets.UTF_8), "application/json", headers)
                .flatMap(r -> r.body().collectList().map(parts -> {
                    StringBuilder sb = new StringBuilder();
                    parts.forEach(p -> sb.append(new String(p, StandardCharsets.UTF_8)));
                    return r.status() + " " + sb;
                }));
    }

    @Test
    @DisplayName("a GET reaches MAAS with the user's token and the client credentials, parameters encoded as values")
    void getWithTokenAndCredentials() throws Exception {
        maas.enqueue(json("[{\"name\":\"Marché\"}]"));
        Map<String, List<String>> q = new LinkedHashMap<>();
        q.put("query", List.of("rue & café +1"));
        q.put("lat", List.of("3.86"));

        StepVerifier.create(asUser(relay(MaasScope.USER, "GET", List.of("places", "search"), q, null), "tok-1"))
                .assertNext(r -> assertThat(r).isEqualTo("200 [{\"name\":\"Marché\"}]")).verifyComplete();

        RecordedRequest sent = maas.takeRequest();
        assertThat(sent.getMethod()).isEqualTo("GET");
        assertThat(sent.getPath()).startsWith("/maas-api/v1/places/search?");
        assertThat(sent.getRequestUrl().queryParameter("query")).isEqualTo("rue & café +1");
        assertThat(sent.getRequestUrl().queryParameter("lat")).isEqualTo("3.86");
        assertThat(sent.getHeader("Authorization")).isEqualTo("Bearer tok-1");
        assertThat(sent.getHeader("X-Client-Id")).isEqualTo("client-x");
        assertThat(sent.getHeader("X-Api-Key")).isEqualTo("key-y");
    }

    @Test
    @DisplayName("path segments are encoded as values: a slash typed in a place reference cannot change the address")
    void segmentsAreEncoded() throws Exception {
        maas.enqueue(json("{}"));
        StepVerifier.create(asUser(relay(MaasScope.USER, "GET", List.of("places", "osm:n9"), Map.of(), null), "t"))
                .expectNextCount(1).verifyComplete();
        assertThat(maas.takeRequest().getPath()).isEqualTo("/maas-api/v1/places/osm%3An9");

        maas.enqueue(json("{}"));
        StepVerifier.create(asUser(relay(MaasScope.USER, "GET", List.of("places", "a/b", "reviews"), Map.of(), null), "t"))
                .expectNextCount(1).verifyComplete();
        assertThat(maas.takeRequest().getPath()).isEqualTo("/maas-api/v1/places/a%2Fb/reviews");
    }

    @Test
    @DisplayName("a POST forwards its JSON body and type")
    void postBody() throws Exception {
        maas.enqueue(json("{\"routes\":[]}"));
        String body = "{\"waypoints\":[{\"lat\":3.8,\"lon\":11.5},{\"lat\":3.9,\"lon\":11.6}]}";
        StepVerifier.create(asUser(relay(MaasScope.USER, "POST", List.of("routing", "route"), Map.of(), body), "t"))
                .assertNext(r -> assertThat(r).startsWith("200 ")).verifyComplete();
        RecordedRequest sent = maas.takeRequest();
        assertThat(sent.getMethod()).isEqualTo("POST");
        assertThat(sent.getBody().readUtf8()).isEqualTo(body);
        assertThat(sent.getHeader("Content-Type")).startsWith("application/json");
    }

    @Test
    @DisplayName("MAAS refusals keep their meaning: 404 and 422 are relayed with their body, 401 keeps the known wording")
    void maasAnswers() {
        maas.enqueue(new MockResponse().setResponseCode(404).setHeader("Content-Type", "application/json").setBody("{\"errorCode\":\"NOT_FOUND\"}"));
        maas.enqueue(new MockResponse().setResponseCode(422).setHeader("Content-Type", "application/json").setBody("{\"errorCode\":\"INVALID\"}"));
        maas.enqueue(new MockResponse().setResponseCode(401).setHeader("Content-Type", "application/json")
                .setBody("{\"errorCode\":\"CLIENT_CREDENTIALS_REQUIRED\",\"correlationId\":\"c-1\"}"));
        maas.enqueue(new MockResponse().setResponseCode(500).setBody("boom"));

        StepVerifier.create(asUser(relay(MaasScope.USER, "GET", List.of("places", "x"), Map.of(), null), "t"))
                .assertNext(r -> assertThat(r).isEqualTo("404 {\"errorCode\":\"NOT_FOUND\"}")).verifyComplete();
        StepVerifier.create(asUser(relay(MaasScope.USER, "GET", List.of("places", "y"), Map.of(), null), "t"))
                .assertNext(r -> assertThat(r).startsWith("422 ")).verifyComplete();
        StepVerifier.create(asUser(relay(MaasScope.USER, "GET", List.of("places", "z"), Map.of(), null), "t"))
                .expectErrorSatisfies(e -> {
                    assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(401);
                    assertThat(e.getMessage()).contains("Service cartographique : CLIENT_CREDENTIALS_REQUIRED").contains("c-1");
                }).verify();
        StepVerifier.create(asUser(relay(MaasScope.USER, "GET", List.of("places", "w"), Map.of(), null), "t"))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(502)).verify();
    }

    /** Status, headers and the body read to the end, counted and summed, all inside the reactive pipeline. */
    private record Streamed(int status, String contentType, Map<String, String> headers, long bytes, int sum, byte[] first) {}

    private Mono<Streamed> streamed(Map<String, String> headers, List<String> segments) {
        return service.relay(MaasScope.USER, "GET", segments, Map.of(), null, null, headers).flatMap(r -> r.body()
                .reduce(new long[] {0, 0}, (acc, c) -> {
                    acc[0] += c.length;
                    for (byte b : c) acc[1] += b;
                    return acc;
                })
                .map(acc -> new Streamed(r.status(), r.contentType(), r.headers(), acc[0], (int) acc[1], null)));
    }

    @Test
    @DisplayName("a download far over 8 MiB crosses the Core as a stream, bytes intact")
    void largeDownloadStreams() {
        byte[] big = new byte[24 * 1024 * 1024];
        int expected = 0;
        for (int i = 0; i < big.length; i++) {
            big[i] = (byte) (i * 31);
            expected += big[i];
        }
        maas.enqueue(new MockResponse().setHeader("Content-Type", "application/zip")
                .setHeader("Content-Disposition", "attachment; filename=\"pkg.zip\"").setHeader("ETag", "\"v1\"")
                .setHeader("Accept-Ranges", "bytes").setBody(new okio.Buffer().write(big)));

        int sum = expected;
        StepVerifier.create(asUser(streamed(Map.of(), List.of("offline", "packages", "p1", "download", "tiles")), "t"))
                .assertNext(r -> {
                    assertThat(r.status()).isEqualTo(200);
                    assertThat(r.contentType()).isEqualTo("application/zip");
                    assertThat(r.headers()).containsEntry("Content-Disposition", "attachment; filename=\"pkg.zip\"")
                            .containsEntry("ETag", "\"v1\"").containsEntry("Accept-Ranges", "bytes");
                    assertThat(r.bytes()).isEqualTo(big.length);
                    assertThat(r.sum()).isEqualTo(sum);
                }).verifyComplete();
    }

    @Test
    @DisplayName("Range and If-None-Match go on to MAAS; a 206 and a 304 come back with their headers")
    void resumeAndRevalidate() throws Exception {
        maas.enqueue(new MockResponse().setResponseCode(206).setHeader("Content-Range", "bytes 0-4/10").setHeader("Content-Type", "application/zip").setBody("hello"));
        maas.enqueue(new MockResponse().setResponseCode(304).setHeader("ETag", "\"v1\""));

        List<String> pkg = List.of("offline", "packages", "p1", "download", "tiles");
        StepVerifier.create(asUser(streamed(Map.of("Range", "bytes=0-4"), pkg), "t"))
                .assertNext(r -> {
                    assertThat(r.status()).isEqualTo(206);
                    assertThat(r.headers()).containsEntry("Content-Range", "bytes 0-4/10");
                    assertThat(r.bytes()).isEqualTo(5);
                }).verifyComplete();
        RecordedRequest range = maas.takeRequest();
        assertThat(range.getHeader("Range")).isEqualTo("bytes=0-4");
        assertThat(range.getHeader("Accept-Encoding")).isEqualTo("identity");

        StepVerifier.create(asUser(streamed(Map.of("If-None-Match", "\"v1\""), pkg), "t"))
                .assertNext(r -> assertThat(r.status()).isEqualTo(304)).verifyComplete();
        assertThat(maas.takeRequest().getHeader("If-None-Match")).isEqualTo("\"v1\"");
    }

    @Test
    @DisplayName("cache: the same GET twice costs MAAS one call; the answer carries the same body")
    void cacheHit() throws Exception {
        maas.enqueue(json("[{\"name\":\"Marché\"}]"));
        Map<String, List<String>> q = Map.of("lat", List.of("3.86"), "lon", List.of("11.51"));
        for (int i = 0; i < 3; i++) {
            StepVerifier.create(asUser(relay(MaasScope.USER, "GET", List.of("places", "nearby"), q, null), "t"))
                    .assertNext(r -> assertThat(r).isEqualTo("200 [{\"name\":\"Marché\"}]")).verifyComplete();
        }
        assertThat(maas.getRequestCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("cache: TENANT data is never shared between tenants (a PRIVATE place), GLOBAL data is")
    void cacheScopes() throws Exception {
        maas.enqueue(json("[\"of-a\"]"));
        maas.enqueue(json("[\"of-b\"]"));
        Map<String, List<String>> q = Map.of("lat", List.of("3.86"), "lon", List.of("11.51"));
        StepVerifier.create(asUser(relay(MaasScope.USER, "GET", List.of("places", "nearby"), q, null), "t", "tenant-a"))
                .assertNext(r -> assertThat(r).isEqualTo("200 [\"of-a\"]")).verifyComplete();
        StepVerifier.create(asUser(relay(MaasScope.USER, "GET", List.of("places", "nearby"), q, null), "t", "tenant-b"))
                .assertNext(r -> assertThat(r).isEqualTo("200 [\"of-b\"]")).verifyComplete();
        StepVerifier.create(asUser(relay(MaasScope.USER, "GET", List.of("places", "nearby"), q, null), "t", "tenant-a"))
                .assertNext(r -> assertThat(r).isEqualTo("200 [\"of-a\"]")).verifyComplete();
        assertThat(maas.getRequestCount()).isEqualTo(2);

        // no tenant in the token: nothing tenant-scoped is shared, every call goes to MAAS
        maas.enqueue(json("[1]"));
        maas.enqueue(json("[2]"));
        StepVerifier.create(asUser(relay(MaasScope.USER, "GET", List.of("places", "nearby"), q, null), "t", null)).expectNextCount(1).verifyComplete();
        StepVerifier.create(asUser(relay(MaasScope.USER, "GET", List.of("places", "nearby"), q, null), "t", null)).expectNextCount(1).verifyComplete();
        assertThat(maas.getRequestCount()).isEqualTo(4);

        // GLOBAL: a style is the same for everybody, whatever the tenant
        maas.enqueue(json("{\"styleJson\":\"{}\"}"));
        for (String tenant : new String[] {"tenant-a", "tenant-b", null}) {
            StepVerifier.create(asUser(relay(MaasScope.USER, "GET", List.of("tiles", "styles", "by-name", "basemap"), Map.of(), null), "t", tenant))
                    .expectNextCount(1).verifyComplete();
        }
        assertThat(maas.getRequestCount()).isEqualTo(5);
    }

    @Test
    @DisplayName("cache: only a 200 is kept; MAAS no-store/private, Range, a POST and per-person data are never kept")
    void neverKept() {
        Map<String, List<String>> q = Map.of("lat", List.of("1"), "lon", List.of("1"));
        // 404 then 200: the 404 is not kept
        maas.enqueue(new MockResponse().setResponseCode(404).setHeader("Content-Type", "application/json").setBody("{}"));
        maas.enqueue(json("[]"));
        StepVerifier.create(asUser(relay(MaasScope.USER, "GET", List.of("places", "nearby"), q, null), "t")).expectNextCount(1).verifyComplete();
        StepVerifier.create(asUser(relay(MaasScope.USER, "GET", List.of("places", "nearby"), q, null), "t")).expectNextCount(1).verifyComplete();
        assertThat(maas.getRequestCount()).isEqualTo(2);

        // MAAS says no-store: asked again each time
        maas.enqueue(json("[]").setHeader("Cache-Control", "no-store"));
        maas.enqueue(json("[]").setHeader("Cache-Control", "no-store"));
        Map<String, List<String>> q2 = Map.of("lat", List.of("2"), "lon", List.of("2"));
        StepVerifier.create(asUser(relay(MaasScope.USER, "GET", List.of("places", "nearby"), q2, null), "t")).expectNextCount(1).verifyComplete();
        StepVerifier.create(asUser(relay(MaasScope.USER, "GET", List.of("places", "nearby"), q2, null), "t")).expectNextCount(1).verifyComplete();
        assertThat(maas.getRequestCount()).isEqualTo(4);

        // per-person data (history) and a POST: never kept
        for (int i = 0; i < 2; i++) {
            maas.enqueue(json("[]"));
            StepVerifier.create(asUser(relay(MaasScope.USER, "GET", List.of("routing", "history"), Map.of(), null), "t")).expectNextCount(1).verifyComplete();
        }
        for (int i = 0; i < 2; i++) {
            maas.enqueue(json("{}"));
            StepVerifier.create(asUser(relay(MaasScope.USER, "POST", List.of("routing", "route"), Map.of(), "{}"), "t")).expectNextCount(1).verifyComplete();
        }
        assertThat(maas.getRequestCount()).isEqualTo(8);
    }

    @Test
    @DisplayName("cache switched off: every call goes to MAAS")
    void cacheOff() {
        LinkMaasProperties off = props();
        off.setRelayCacheEnabled(false);
        MaasGatewayService plain = serviceWith(off);
        Map<String, List<String>> q = Map.of("lat", List.of("3"), "lon", List.of("3"));
        for (int i = 0; i < 2; i++) {
            maas.enqueue(json("[]"));
            StepVerifier.create(asUser(relay(plain, MaasScope.USER, "GET", List.of("places", "nearby"), q, null, Map.of()), "t"))
                    .expectNextCount(1).verifyComplete();
        }
        assertThat(maas.getRequestCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("what the catalogue or the scope does not allow never reaches MAAS")
    void refusedBeforeMaas() {
        // unknown route, administrator operation on the user route, administrator route for a user operation
        assertStatus(relay(MaasScope.USER, "GET", List.of("nope"), Map.of(), null), 404);
        assertStatus(relay(MaasScope.USER, "POST", List.of("geo-data", "regions", "cm", "ingestions"), Map.of(), "{}"), 404);
        assertStatus(relay(MaasScope.ADMIN, "GET", List.of("places", "nearby"), Map.of("lat", List.of("1"), "lon", List.of("1")), null), 404);
        // parameters the operation does not declare, braces, long values, body where none is expected, too large a body
        assertStatus(relay(MaasScope.USER, "GET", List.of("places", "nearby"), Map.of("evil", List.of("1")), null), 400);
        assertStatus(relay(MaasScope.USER, "GET", List.of("places", "search"), Map.of("query", List.of("{x}")), null), 400);
        assertStatus(relay(MaasScope.USER, "GET", List.of("places", "search"), Map.of("query", List.of("a".repeat(501))), null), 400);
        assertStatus(relay(MaasScope.USER, "GET", List.of("places", "nearby"), Map.of(), "{}"), 400);
        assertStatus(relay(MaasScope.USER, "POST", List.of("routing", "route"), Map.of(), "x".repeat(MaasGatewayService.MAX_BODY_BYTES + 1)), 413);
        assertThat(maas.getRequestCount()).isZero();
    }

    @Test
    @DisplayName("an administrator operation is served on the administrator route")
    void adminRoute() throws Exception {
        maas.enqueue(json("[]"));
        StepVerifier.create(asUser(relay(MaasScope.ADMIN, "GET", List.of("moderation", "pending"), Map.of(), null), "adm"))
                .assertNext(r -> assertThat(r).isEqualTo("200 []")).verifyComplete();
        assertThat(maas.takeRequest().getPath()).isEqualTo("/maas-api/v1/moderation/pending");
    }

    @Test
    @DisplayName("without a user token: 401 and no call")
    void noTokenNoCall() {
        StepVerifier.create(relay(MaasScope.USER, "GET", List.of("places", "x"), Map.of(), null))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED)).verify();
        assertThat(maas.getRequestCount()).isZero();
    }

    private void assertStatus(Mono<String> pipeline, int status) {
        StepVerifier.create(asUser(pipeline, "t")).expectErrorSatisfies(e ->
                assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(status)).verify();
    }
}
