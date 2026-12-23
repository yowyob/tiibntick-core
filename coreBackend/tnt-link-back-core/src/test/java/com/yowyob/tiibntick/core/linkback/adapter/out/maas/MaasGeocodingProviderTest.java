package com.yowyob.tiibntick.core.linkback.adapter.out.maas;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.geo.domain.exception.GeoNotFoundException;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.config.LinkMaasConfig;
import com.yowyob.tiibntick.core.linkback.config.LinkMaasProperties;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** D-237: the geo module geocodes through Yowyob Location &amp; Maps with the user's token. */
@DisplayName("MaasGeocodingProvider — geocode, reverse and nearby through MAAS")
class MaasGeocodingProviderTest {

    private MockWebServer maas;
    private MaasGeocodingProvider provider;

    @BeforeEach
    void start() throws IOException {
        maas = new MockWebServer();
        maas.start();
        LinkMaasProperties props = new LinkMaasProperties();
        props.setBaseUrl(maas.url("/maas-api/v1").toString().replaceAll("/$", ""));
        props.setClientId("client-x");
        props.setApiKey("key-y");
        ObjectMapper mapper = new ObjectMapper();
        provider = new MaasGeocodingProvider(new MaasGatewayAdapter(new LinkMaasConfig().linkMaasWebClient(props), mapper), mapper);
    }

    @AfterEach
    void stop() throws IOException {
        maas.shutdown();
    }

    private static <T> Mono<T> asUser(Mono<T> m) {
        Jwt jwt = Jwt.withTokenValue("tok").header("alg", "none").subject("u")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600)).build();
        return m.contextWrite(ReactiveSecurityContextHolder.withAuthentication(new JwtAuthenticationToken(jwt, List.of())));
    }

    private static MockResponse json(String body) {
        return new MockResponse().setHeader("Content-Type", "application/json").setBody(body);
    }

    @Test
    @DisplayName("forward: the most confident match, asked with the user's token and the client credentials")
    void forward() throws Exception {
        maas.enqueue(json("[{\"matchedAddress\":\"Rue X\",\"location\":{\"lat\":4.0,\"lon\":9.7},\"confidence\":0.3},"
                + "{\"matchedAddress\":\"Bastos, Yaoundé\",\"location\":{\"lat\":3.89,\"lon\":11.51},\"confidence\":0.8}]"));
        StepVerifier.create(asUser(provider.geocode("Bastos", "Yaoundé")))
                .assertNext(r -> {
                    assertThat(r.coordinates().latitude()).isEqualTo(3.89);
                    assertThat(r.coordinates().longitude()).isEqualTo(11.51);
                    assertThat(r.displayName()).isEqualTo("Bastos, Yaoundé");
                    assertThat(r.confidence()).isEqualTo(0.8);
                    assertThat(r.cityCode()).isEqualToIgnoringCase("Yaoundé");
                }).verifyComplete();
        RecordedRequest sent = maas.takeRequest();
        assertThat(sent.getPath()).startsWith("/maas-api/v1/geocode/forward?");
        assertThat(sent.getRequestUrl().queryParameter("query")).isEqualTo("Bastos, Yaoundé");
        assertThat(sent.getHeader("Authorization")).isEqualTo("Bearer tok");
        assertThat(sent.getHeader("X-Client-Id")).isEqualTo("client-x");
    }

    @Test
    @DisplayName("forward: no match is a not-found, a MAAS refusal is an error (never a made-up position)")
    void forwardNothing() {
        maas.enqueue(json("[]"));
        StepVerifier.create(asUser(provider.geocode("nowhere", null))).expectError(GeoNotFoundException.class).verify();
        maas.enqueue(json("{\"errorCode\":\"CLIENT_CREDENTIALS_REQUIRED\"}").setResponseCode(401));
        StepVerifier.create(asUser(provider.geocode("x", null))).expectError(ResponseStatusException.class).verify();
        maas.enqueue(json("{\"errorCode\":\"NOT_FOUND\"}").setResponseCode(404));
        StepVerifier.create(asUser(provider.geocode("x", null))).expectError(IllegalStateException.class).verify();
    }

    @Test
    @DisplayName("without a user token (an event listener) MAAS is not called at all")
    void noUserNoCall() {
        StepVerifier.create(provider.geocode("Bastos", null)).expectError(ResponseStatusException.class).verify();
        assertThat(maas.getRequestCount()).isZero();
    }

    @Test
    @DisplayName("reverse and nearby")
    void reverseAndNearby() throws Exception {
        maas.enqueue(json("{\"location\":{\"lat\":3.86,\"lon\":11.5},\"nearestAddress\":\"Av. Kennedy\",\"distanceMeters\":12}"));
        StepVerifier.create(asUser(provider.reverseGeocode(GeoPoint.of(3.86, 11.5))))
                .assertNext(r -> assertThat(r.displayName()).isEqualTo("Av. Kennedy")).verifyComplete();
        assertThat(maas.takeRequest().getPath()).startsWith("/maas-api/v1/geocode/reverse?");

        maas.enqueue(json("[{\"name\":\"Marché Mfoundi\",\"location\":{\"lat\":3.866,\"lon\":11.517},\"verified\":true},"
                + "{\"name\":\"Sans position\"}]"));
        StepVerifier.create(asUser(provider.searchNearby(GeoPoint.of(3.86, 11.5), 2.0).collectList()))
                .assertNext(l -> {
                    assertThat(l).hasSize(1);
                    assertThat(l.get(0).displayName()).isEqualTo("Marché Mfoundi");
                    assertThat(l.get(0).confidence()).isEqualTo(0.9);
                }).verifyComplete();
        RecordedRequest nearby = maas.takeRequest();
        assertThat(nearby.getPath()).startsWith("/maas-api/v1/places/nearby?");
        assertThat(nearby.getRequestUrl().queryParameter("radiusMeters")).isEqualTo("2000");
    }
}
