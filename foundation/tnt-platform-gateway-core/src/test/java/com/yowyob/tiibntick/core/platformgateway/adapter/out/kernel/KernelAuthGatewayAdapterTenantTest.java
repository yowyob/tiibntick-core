package com.yowyob.tiibntick.core.platformgateway.adapter.out.kernel;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.web.reactive.function.client.WebClient;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The Kernel scopes its public auth routes with {@code X-Tenant-Id}. Measured on 2026-12-19: the Core relayed
 * {@code POST /api/auth/otp} without it, the Kernel saw an empty tenant, refused to deliver the OTP and answered 503;
 * {@code /login} answered {@code TENANT_REQUIRED} for the same reason. The caller's header must reach the Kernel, only
 * when it is a UUID, and nothing must be invented when it is absent.
 */
class KernelAuthGatewayAdapterTenantTest {

    private static final String TENANT = "0b8f5c1e-3a7d-4e2b-9c61-2f4d8a7e1b30";
    private static final String OK = "{\"success\":true,\"data\":null,\"message\":null,\"errorCode\":null,\"timestamp\":null}";
    private static final String NONE = "<absent>";

    private HttpServer kernel;
    /** Kernel path -> X-Tenant-Id it received. */
    private final Map<String, String> tenantSeen = new ConcurrentHashMap<>();
    private final Map<String, String> authorizationSeen = new ConcurrentHashMap<>();
    private KernelAuthGatewayAdapter adapter;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void startStubKernel() throws Exception {
        kernel = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        kernel.createContext("/", ex -> {
            String path = ex.getRequestURI().getPath();
            String tenant = ex.getRequestHeaders().getFirst("X-Tenant-Id");
            String auth = ex.getRequestHeaders().getFirst("Authorization");
            tenantSeen.put(path, tenant == null ? NONE : tenant);
            authorizationSeen.put(path, auth == null ? NONE : auth);
            ex.getRequestBody().readAllBytes();
            byte[] bytes = OK.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(200, bytes.length);
            ex.getResponseBody().write(bytes);
            ex.close();
        });
        kernel.start();
        adapter = new KernelAuthGatewayAdapter(WebClient.builder()
                .codecs(c -> c.defaultCodecs().jackson2JsonEncoder(new org.springframework.http.codec.json.Jackson2JsonEncoder()))
                .baseUrl("http://127.0.0.1:" + kernel.getAddress().getPort()).build());
    }

    @AfterEach
    void stopStubKernel() {
        kernel.stop(0);
    }

    @Test
    void theOtpRequestCarriesTheCallersTenant() {
        adapter.invokeAuth(HttpMethod.POST, "/api/auth/otp", mapper.createObjectNode().put("channel", "SMS"), null, TENANT).block();

        assertThat(tenantSeen.get("/api/auth/otp")).isEqualTo(TENANT);
    }

    @Test
    void theLoginRequestCarriesTheCallersTenant() {
        adapter.invokeAuth(HttpMethod.POST, "/api/auth/login", mapper.createObjectNode().put("principal", "p"), null, TENANT).block();

        assertThat(tenantSeen.get("/api/auth/login")).isEqualTo(TENANT);
    }

    @Test
    void theTenantDoesNotReplaceTheCallersBearer() {
        adapter.invokeAuth(HttpMethod.POST, "/api/auth/mfa/disable", null, "Bearer user-token", TENANT).block();

        assertThat(tenantSeen.get("/api/auth/mfa/disable")).isEqualTo(TENANT);
        assertThat(authorizationSeen.get("/api/auth/mfa/disable")).isEqualTo("Bearer user-token");
    }

    @Test
    void aTenantThatIsNotAUuidIsNotForwarded() {
        adapter.invokeAuth(HttpMethod.POST, "/api/auth/otp", mapper.createObjectNode(), null, "not-a-uuid").block();
        adapter.invokeAuth(HttpMethod.POST, "/api/auth/login", mapper.createObjectNode(), null, "1-2-3-4-5").block();

        assertThat(tenantSeen.get("/api/auth/otp")).isEqualTo(NONE);
        assertThat(tenantSeen.get("/api/auth/login")).isEqualTo(NONE);
    }

    @Test
    void anAbsentTenantStaysAbsent() {
        adapter.invokeAuth(HttpMethod.POST, "/api/auth/otp", mapper.createObjectNode(), null, null).block();
        adapter.invokeAuth(HttpMethod.POST, "/api/auth/login", mapper.createObjectNode(), null, "  ").block();

        assertThat(tenantSeen.get("/api/auth/otp")).isEqualTo(NONE);
        assertThat(tenantSeen.get("/api/auth/login")).isEqualTo(NONE);
    }

    @Test
    void theTenantCheckAcceptsOnlyCanonicalUuids() {
        assertThat(KernelAuthGatewayAdapter.tenantOrNull(HttpMethod.POST, "/p", TENANT)).hasToString(TENANT);
        assertThat(KernelAuthGatewayAdapter.tenantOrNull(HttpMethod.POST, "/p", TENANT.toUpperCase())).hasToString(TENANT);
        assertThat(KernelAuthGatewayAdapter.tenantOrNull(HttpMethod.POST, "/p", "1-2-3-4-5")).isNull();
        assertThat(KernelAuthGatewayAdapter.tenantOrNull(HttpMethod.POST, "/p", TENANT + "\r\nX-Evil: 1")).isNull();
        assertThat(KernelAuthGatewayAdapter.tenantOrNull(HttpMethod.POST, "/p", null)).isNull();
    }
}
