package com.yowyob.tiibntick.core.platformgateway.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.platformgateway.application.port.out.IKernelAuthGatewayPort;
import com.yowyob.tiibntick.core.platformgateway.domain.model.KernelApiEnvelope;
import com.yowyob.tiibntick.core.platformgateway.domain.model.KernelAuthResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import reactor.core.publisher.Mono;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The service sits between the controller and the Kernel adapter: the caller's {@code X-Tenant-Id} must cross it
 * unchanged, or the Kernel sees an empty tenant again (lot C-63).
 */
@DisplayName("KernelAuthGatewayService — relays the caller's tenant to the port unchanged")
class KernelAuthGatewayServiceTenantTest {

    private static final String TENANT = "0b8f5c1e-3a7d-4e2b-9c61-2f4d8a7e1b30";

    private final IKernelAuthGatewayPort port = mock(IKernelAuthGatewayPort.class);
    private final KernelAuthGatewayService service = new KernelAuthGatewayService(port);
    private final JsonNode body = new ObjectMapper().createObjectNode().put("channel", "SMS");

    private void portAnswers() {
        when(port.invokeAuth(any(), any(), any(), any(), any()))
                .thenReturn(Mono.just(new KernelAuthResult(200, new KernelApiEnvelope(true, null, "ok", null, null))));
    }

    @Test
    @DisplayName("the tenant received is the tenant passed to the port, with the other arguments")
    void theTenantReachesThePort() {
        portAnswers();

        service.callAuth(HttpMethod.POST, "/api/auth/otp", body, "Bearer a", TENANT).block();

        verify(port).invokeAuth(HttpMethod.POST, "/api/auth/otp", body, "Bearer a", TENANT);
    }

    @Test
    @DisplayName("no tenant received, no tenant passed")
    void noTenantStaysNoTenant() {
        portAnswers();

        service.callAuth(HttpMethod.POST, "/api/auth/login", body, null, null).block();

        verify(port).invokeAuth(HttpMethod.POST, "/api/auth/login", body, null, null);
    }
}
