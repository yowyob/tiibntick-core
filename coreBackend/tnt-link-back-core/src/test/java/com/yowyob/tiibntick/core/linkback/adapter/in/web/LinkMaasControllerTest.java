package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.linkback.adapter.out.maas.MaasGatewayAdapter;
import com.yowyob.tiibntick.core.linkback.application.service.MaasCatalogue;
import com.yowyob.tiibntick.core.linkback.application.service.MaasGatewayService;
import com.yowyob.tiibntick.core.linkback.config.LinkMaasConfig;
import com.yowyob.tiibntick.core.linkback.config.LinkMaasProperties;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** The web layer of the relay: address read after the prefix, query, body, and the MAAS answer written back (D-236). */
@DisplayName("Yowyob Location & Maps relay — routes")
class LinkMaasControllerTest {

    private MockWebServer maas;
    private WebTestClient user;
    private WebTestClient admin;

    @BeforeEach
    void start() throws IOException {
        maas = new MockWebServer();
        maas.start();
        LinkMaasProperties props = new LinkMaasProperties();
        props.setBaseUrl(maas.url("/maas-api/v1").toString().replaceAll("/$", ""));
        MaasGatewayService service = new MaasGatewayService(new MaasCatalogue(),
                new MaasGatewayAdapter(new LinkMaasConfig().linkMaasWebClient(props), new ObjectMapper()), props);
        Jwt jwt = Jwt.withTokenValue("route-token").header("alg", "none").subject("u")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600)).build();
        var signedIn = new JwtAuthenticationToken(jwt, List.of());
        user = WebTestClient.bindToController(new LinkMaasController(service))
                .webFilter((ex, chain) -> chain.filter(ex).contextWrite(ReactiveSecurityContextHolder.withAuthentication(signedIn)))
                .build();
        admin = WebTestClient.bindToController(new LinkMaasAdminController(service))
                .webFilter((ex, chain) -> chain.filter(ex).contextWrite(ReactiveSecurityContextHolder.withAuthentication(signedIn)))
                .build();
    }

    @AfterEach
    void stop() throws IOException {
        maas.shutdown();
    }

    @Test
    @DisplayName("GET .../maas/places/nearby?... is MAAS places/nearby; the answer comes back with its status and type")
    void get() throws Exception {
        maas.enqueue(new MockResponse().setHeader("Content-Type", "application/json").setBody("[{\"name\":\"Marché\"}]"));
        user.get().uri("/api/v1/platform/link/maas/places/nearby?lat=3.86&lon=11.51&radiusMeters=500")
                .exchange().expectStatus().isOk().expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectHeader().valueEquals("Cache-Control", "no-store")
                .expectBody().jsonPath("$[0].name").isEqualTo("Marché");
        RecordedRequest sent = maas.takeRequest();
        assertThat(sent.getPath()).startsWith("/maas-api/v1/places/nearby?");
        assertThat(sent.getRequestUrl().queryParameter("radiusMeters")).isEqualTo("500");
        assertThat(sent.getHeader("Authorization")).isEqualTo("Bearer route-token");
    }

    @Test
    @DisplayName("POST body is forwarded; the catalogue is listed on the bare prefix")
    void postAndList() throws Exception {
        maas.enqueue(new MockResponse().setHeader("Content-Type", "application/json").setBody("{\"routes\":[]}"));
        user.post().uri("/api/v1/platform/link/maas/routing/route").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"waypoints\":[]}").exchange().expectStatus().isOk().expectBody().jsonPath("$.routes").isArray();
        assertThat(maas.takeRequest().getBody().readUtf8()).isEqualTo("{\"waypoints\":[]}");

        user.get().uri("/api/v1/platform/link/maas").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(48).jsonPath("$[?(@.scope=='ADMIN')]").isEmpty();
        admin.get().uri("/api/v1/platform/link/maas-admin").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(22);
    }

    @Test
    @DisplayName("refusals: unknown route 404, administrator operation on the user route 404, unknown parameter 400; MAAS is not called")
    void refusals() {
        user.get().uri("/api/v1/platform/link/maas/nope").exchange().expectStatus().isNotFound();
        user.get().uri("/api/v1/platform/link/maas/moderation/pending").exchange().expectStatus().isNotFound();
        user.get().uri("/api/v1/platform/link/maas/places/nearby?lat=1&lon=1&evil=2").exchange().expectStatus().isBadRequest();
        admin.get().uri("/api/v1/platform/link/maas-admin/places/nearby?lat=1&lon=1").exchange().expectStatus().isNotFound();
        assertThat(maas.getRequestCount()).isZero();
    }

    @Test
    @DisplayName("MAAS 404 is relayed with its body; a MAAS 401 reads as the known 'Service cartographique' refusal")
    void maasErrors() {
        maas.enqueue(new MockResponse().setResponseCode(404).setHeader("Content-Type", "application/json").setBody("{\"errorCode\":\"NOT_FOUND\"}"));
        user.get().uri("/api/v1/platform/link/maas/places/unknown-ref").exchange().expectStatus().isNotFound()
                .expectBody().jsonPath("$.errorCode").isEqualTo("NOT_FOUND");
        maas.enqueue(new MockResponse().setResponseCode(401).setHeader("Content-Type", "application/json").setBody("{\"errorCode\":\"CLIENT_CREDENTIALS_REQUIRED\"}"));
        user.get().uri("/api/v1/platform/link/maas/places/some-ref").exchange().expectStatus().isUnauthorized();
    }
}
