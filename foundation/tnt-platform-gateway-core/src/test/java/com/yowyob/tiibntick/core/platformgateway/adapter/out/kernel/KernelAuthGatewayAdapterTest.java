package com.yowyob.tiibntick.core.platformgateway.adapter.out.kernel;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.yowyob.tiibntick.core.platformgateway.domain.model.KernelApiEnvelope;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * What the Core says when the Kernel answers with something that is not its own envelope. The live case that led to
 * this (kernel-core-dev, 2026-12-13): {@code POST /api/auth/otp} without {@code purpose} answers HTTP 503 with
 * {@code {"status":503,"error":"Service Unavailable","requestId":"..."}}; the Core used to turn it into a fixed
 * sentence and drop the body, so neither the mobile developer nor the Kernel maintainer had anything to search for.
 */
class KernelAuthGatewayAdapterTest {

    private static final String SPRING_503 = "{\"timestamp\":\"2026-12-13T17:27:39.706Z\",\"path\":\"/kernel-api/api/auth/otp\","
            + "\"status\":503,\"error\":\"Service Unavailable\",\"requestId\":\"45e19301-6882\"}";

    private HttpServer kernel;
    private final AtomicReference<String> seen = new AtomicReference<>();
    private final AtomicReference<String> seenBody = new AtomicReference<>();
    private volatile int status = 200;
    private volatile String reply = "";
    private KernelAuthGatewayAdapter adapter;

    @BeforeEach
    void startStubKernel() throws Exception {
        kernel = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        kernel.createContext("/", ex -> {
            seen.set(ex.getRequestMethod() + " " + ex.getRequestURI());
            seenBody.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            answer(ex);
        });
        kernel.start();
        // Jackson 2 first, as in the assembled app: the Core forwards com.fasterxml JsonNode bodies, which a
        // Jackson 3 encoder would write as a plain bean
        adapter = new KernelAuthGatewayAdapter(WebClient.builder()
                .codecs(c -> c.defaultCodecs().jackson2JsonEncoder(new org.springframework.http.codec.json.Jackson2JsonEncoder()))
                .baseUrl("http://127.0.0.1:" + kernel.getAddress().getPort()).build());
    }

    @AfterEach
    void stopStubKernel() {
        kernel.stop(0);
    }

    private void answer(HttpExchange ex) throws IOException {
        byte[] bytes = reply.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            ex.getResponseBody().write(bytes);
        }
        ex.close();
    }

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void theKernelEnvelopeIsRelayedAsIs() {
        status = 400;
        reply = "{\"success\":false,\"data\":null,\"message\":\"This OTP purpose is reserved.\","
                + "\"errorCode\":\"AUTH_INVALID_REQUEST\",\"timestamp\":\"2026-12-13T15:02:00Z\"}";

        var result = adapter.invokeAuth(HttpMethod.POST, "/api/auth/otp", mapper.createObjectNode().put("channel", "SMS"), null, null).block();

        assertThat(result.httpStatus()).isEqualTo(400);
        assertThat(result.envelope().errorCode()).isEqualTo("AUTH_INVALID_REQUEST");
        assertThat(result.envelope().message()).isEqualTo("This OTP purpose is reserved.");
    }

    @Test
    void aFrameworkErrorPageKeepsItsStatusRequestIdAndError() {
        status = 503;
        reply = SPRING_503;

        var result = adapter.invokeAuth(HttpMethod.POST, "/api/auth/otp", mapper.createObjectNode(), null, null).block();

        assertThat(result.httpStatus()).isEqualTo(503);
        assertThat(result.envelope().success()).isFalse();
        assertThat(result.envelope().errorCode()).isEqualTo("KERNEL_HTTP_503");
        assertThat(result.envelope().message())
                .contains("HTTP 503", "Service Unavailable", "45e19301-6882")
                .doesNotContain("non-JSON");
    }

    @Test
    void anEmptyErrorBodyIsSaidToBeEmpty() {
        status = 503;
        reply = "";

        var result = adapter.invokeAuth(HttpMethod.POST, "/api/auth/otp", mapper.createObjectNode(), null, null).block();

        assertThat(result.envelope().errorCode()).isEqualTo("KERNEL_HTTP_503");
        assertThat(result.envelope().message()).isEqualTo("Kernel answered HTTP 503 with an empty body");
    }

    @Test
    void anHtmlPageIsShortenedToOneLine() {
        status = 502;
        reply = "<html>\n<body>\n  <h1>Bad Gateway</h1>\n" + "x".repeat(2000) + "\n</body></html>";

        var result = adapter.invokeAuth(HttpMethod.POST, "/api/auth/login", mapper.createObjectNode(), null, null).block();

        assertThat(result.envelope().errorCode()).isEqualTo("KERNEL_HTTP_502");
        assertThat(result.envelope().message()).contains("Bad Gateway").doesNotContain("\n");
        assertThat(result.envelope().message().length())
                .isLessThan("Kernel answered HTTP 502 with an unexpected response: ".length() + KernelAuthGatewayAdapter.EXCERPT_LENGTH + 10);
    }

    @Test
    void aSuccessfulEmptyAnswerStaysASuccess() {
        status = 200;
        reply = "";

        var result = adapter.invokeAuth(HttpMethod.POST, "/api/auth/logout", null, "Bearer t", null).block();

        assertThat(result.envelope().success()).isTrue();
    }

    @Test
    void aSuccessfulAnswerThatIsNotTheEnvelopeIsNotTakenForASuccess() {
        status = 200;
        reply = "{\"hello\":\"world\"}";

        var result = adapter.invokeAuth(HttpMethod.POST, "/api/auth/otp", mapper.createObjectNode(), null, null).block();

        assertThat(result.envelope().success()).isFalse();
        assertThat(result.envelope().errorCode()).isEqualTo("KERNEL_UNEXPECTED_RESPONSE");
    }

    @Test
    void getAndDeleteReachTheKernelWithTheirMethodQueryAndBody() {
        status = 200;
        reply = "{\"success\":true,\"data\":[],\"message\":null,\"errorCode\":null,\"timestamp\":null}";

        adapter.invokeAuth(HttpMethod.GET, "/api/auth/me/workspaces?serviceCode=TNT", null, "Bearer t", null).block();
        assertThat(seen.get()).isEqualTo("GET /api/auth/me/workspaces?serviceCode=TNT");

        JsonNode body = mapper.createObjectNode().put("confirmationCode", "123456");
        adapter.invokeAuth(HttpMethod.DELETE, "/api/auth/me/spaces/00000000-0000-0000-0000-000000000001", body, "Bearer t", null).block();
        assertThat(seen.get()).isEqualTo("DELETE /api/auth/me/spaces/00000000-0000-0000-0000-000000000001");
        assertThat(seenBody.get()).contains("123456");
    }

    @Test
    void theExcerptHasNoControlCharactersAndIsCapped() {
        assertThat(KernelAuthGatewayAdapter.excerpt("a\u0000b\r\n\tc   d", 50)).isEqualTo("a b c d");
        assertThat(KernelAuthGatewayAdapter.excerpt("abcdef", 3)).isEqualTo("abc...");
        assertThat(new KernelApiEnvelope(false, null, "m", "c", null).success()).isFalse();
    }
}
