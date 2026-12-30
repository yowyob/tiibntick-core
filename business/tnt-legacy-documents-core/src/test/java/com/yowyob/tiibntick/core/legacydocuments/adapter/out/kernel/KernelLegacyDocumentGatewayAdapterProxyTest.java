package com.yowyob.tiibntick.core.legacydocuments.adapter.out.kernel;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.test.StepVerifier;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * D-382 (audit BOOT-011 / BIL-025): the proxy forwards the caller's own bearer to the Kernel, and never calls it without
 * one; the path, the body and the delay are bounded. Over HTTP, against a stub of the Kernel.
 */
@DisplayName("D-382 — legacy documents proxy : jeton propagé, appel borné")
class KernelLegacyDocumentGatewayAdapterProxyTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private MockWebServer kernel;
    private KernelLegacyDocumentGatewayAdapter adapter;

    @BeforeEach
    void start() throws Exception {
        kernel = new MockWebServer();
        kernel.start();
        adapter = new KernelLegacyDocumentGatewayAdapter(WebClient.builder().baseUrl(kernel.url("/").toString()).build(), 1_000, 2_500);
    }

    @AfterEach
    void stop() throws Exception {
        kernel.shutdown();
    }

    private static final String OK = "{\"success\":true,\"data\":{\"id\":1}}";

    @Test
    @DisplayName("the caller's bearer is sent unchanged to the Kernel, with the method, the path and the query")
    void theCallersTokenIsPropagated() throws Exception {
        kernel.enqueue(new MockResponse().setHeader("Content-Type", "application/json").setBody(OK));
        var query = new LinkedMultiValueMap<String, String>();
        query.add("page", "2");

        var result = adapter.invoke(HttpMethod.GET, "/api/v1/bon-livraison/5b6dd00a-8f1c-4a8e-bb73-0d6e0d2a9a11", query, null,
                "Bearer user-jwt-123").block();

        assertThat(result.httpStatus()).isEqualTo(200);
        RecordedRequest sent = kernel.takeRequest(5, TimeUnit.SECONDS);
        assertThat(sent.getHeader("Authorization")).isEqualTo("Bearer user-jwt-123");
        assertThat(sent.getMethod()).isEqualTo("GET");
        assertThat(sent.getPath()).isEqualTo("/api/v1/bon-livraison/5b6dd00a-8f1c-4a8e-bb73-0d6e0d2a9a11?page=2");
    }

    @Test
    @DisplayName("without a user token (none, empty, or not a Bearer) nothing reaches the Kernel: 401")
    void withoutAUserTokenNothingIsSent() {
        for (String missing : new String[]{null, "", "   ", "Bearer ", "Basic dXNlcjpwdw==", "user-jwt"}) {
            StepVerifier.create(adapter.invoke(HttpMethod.GET, "/api/v1/bon-livraison/1", new LinkedMultiValueMap<>(), null, missing))
                    .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(401))
                    .verify();
        }
        assertThat(kernel.getRequestCount()).isZero();
    }

    @Test
    @DisplayName("a traversal or a smuggled separator in an identifier is a 400 and nothing is sent")
    void badIdentifiersAreRefused() {
        for (String bad : new String[]{"/api/v1/bon-livraison/../../admin", "/api/v1/bon-livraison/a%2e%2e", "/api/v1/bon-livraison/a?x=1", "/api/v1/bon-livraison/a/b c",
                "/api/v1/bon-livraison/a;b", "/api/v1/bon-livraison/\u00e9"}) {
            StepVerifier.create(adapter.invoke(HttpMethod.GET, bad, new LinkedMultiValueMap<>(), null, "Bearer t"))
                    .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(400))
                    .verify();
        }
        assertThat(kernel.getRequestCount()).isZero();
    }

    @Test
    @DisplayName("a body over the limit is a 413 and nothing is sent")
    void anOversizedBodyIsRefused() throws Exception {
        JsonNode big = JSON.readTree("{\"note\":\"" + "x".repeat(2_000) + "\"}");
        StepVerifier.create(adapter.invoke(HttpMethod.POST, "/api/v1/bon-livraison", new LinkedMultiValueMap<>(), big, "Bearer t"))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(413))
                .verify();
        assertThat(kernel.getRequestCount()).isZero();
    }

    @Test
    @DisplayName("a Kernel that does not answer in time is a 504, not an open connection")
    void aSlowKernelTimesOut() {
        kernel.enqueue(new MockResponse().setHeader("Content-Type", "application/json").setBody(OK)
                .setBodyDelay(8, TimeUnit.SECONDS));
        StepVerifier.create(adapter.invoke(HttpMethod.GET, "/api/v1/bon-livraison/1", new LinkedMultiValueMap<>(), null, "Bearer t"))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(504))
                .verify();
    }
}
