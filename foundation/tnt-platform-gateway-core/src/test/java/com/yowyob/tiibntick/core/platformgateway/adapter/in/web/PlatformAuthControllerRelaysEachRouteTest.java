package com.yowyob.tiibntick.core.platformgateway.adapter.in.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.platformgateway.application.port.in.ProxyKernelAuthUseCase;
import com.yowyob.tiibntick.core.platformgateway.domain.model.KernelApiEnvelope;
import com.yowyob.tiibntick.core.platformgateway.domain.model.KernelAuthResult;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpMethod;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Every route of {@link PlatformAuthController}, whatever its verb, is a relay: called, it reaches the Kernel route of
 * the same path with the same HTTP method, the caller's bearer and (when there is one) the body. A route added to the
 * controller is covered here without writing a case for it.
 */
class PlatformAuthControllerRelaysEachRouteTest {

    private static final UUID ID = UUID.fromString("11111111-2222-3333-4444-555555555555");

    private final ProxyKernelAuthUseCase useCase = mock(ProxyKernelAuthUseCase.class);
    private final PlatformAuthController controller = new PlatformAuthController(useCase);
    private final JsonNode body = new ObjectMapper().createObjectNode().put("k", "v");

    private record Route(Method method, HttpMethod verb, String path) {}

    private static List<Route> routes() {
        List<Route> out = new ArrayList<>();
        for (Method m : PlatformAuthController.class.getDeclaredMethods()) {
            add(out, m, HttpMethod.GET, m.getAnnotation(GetMapping.class) == null ? null : m.getAnnotation(GetMapping.class).value());
            add(out, m, HttpMethod.POST, m.getAnnotation(PostMapping.class) == null ? null : m.getAnnotation(PostMapping.class).value());
            add(out, m, HttpMethod.PUT, m.getAnnotation(PutMapping.class) == null ? null : m.getAnnotation(PutMapping.class).value());
            add(out, m, HttpMethod.PATCH, m.getAnnotation(PatchMapping.class) == null ? null : m.getAnnotation(PatchMapping.class).value());
            add(out, m, HttpMethod.DELETE, m.getAnnotation(DeleteMapping.class) == null ? null : m.getAnnotation(DeleteMapping.class).value());
        }
        return out;
    }

    private static void add(List<Route> out, Method m, HttpMethod verb, String[] values) {
        if (values != null && values.length > 0) {
            out.add(new Route(m, verb, values[0]));
        }
    }

    private Object[] argumentsOf(Method m) {
        Parameter[] params = m.getParameters();
        Object[] args = new Object[params.length];
        for (int i = 0; i < params.length; i++) {
            Class<?> t = params[i].getType();
            String name = params[i].getName();
            if (t == UUID.class) args[i] = ID;
            else if (t == JsonNode.class) args[i] = body;
            else if (t == Integer.class) args[i] = 25;
            else if (t == String.class && name.equals("authorization")) args[i] = "Bearer a";
            else if (t == String.class && name.equals("tenantHeader")) args[i] = null;
            else if (t == String.class) args[i] = "value-" + i;
            else throw new IllegalStateException("Unexpected parameter " + name + " of " + m.getName());
        }
        return args;
    }

    @Test
    void everyRouteReachesTheKernelRouteOfTheSamePathAndVerb() throws Exception {
        when(useCase.callAuth(any(), any(), any(), any(), any()))
                .thenReturn(Mono.just(new KernelAuthResult(200, new KernelApiEnvelope(true, null, "ok", null, null))));
        List<Route> routes = routes();
        assertThat(routes).as("routes read from the controller").hasSizeGreaterThan(80);
        for (Route r : routes) {
            org.mockito.Mockito.clearInvocations(useCase);
            Object result = r.method().invoke(controller, argumentsOf(r.method()));
            ((Mono<?>) result).block();

            ArgumentCaptor<HttpMethod> verb = ArgumentCaptor.forClass(HttpMethod.class);
            ArgumentCaptor<String> path = ArgumentCaptor.forClass(String.class);
            ArgumentCaptor<String> auth = ArgumentCaptor.forClass(String.class);
            verify(useCase).callAuth(verb.capture(), path.capture(), any(), auth.capture(), any());
            String expected = "/api/auth" + r.path().replaceAll("\\{[^/}]+}", ID.toString());
            assertThat(verb.getValue()).as(r.method().getName()).isEqualTo(r.verb());
            assertThat(path.getValue().split("\\?")[0]).as(r.method().getName()).isEqualTo(expected);
            assertThat(auth.getValue()).as(r.method().getName()).isEqualTo("Bearer a");
        }
    }

    @Test
    void aQueryValueIsEncodedAndCannotAddAnotherParameter() {
        assertThat(PlatformAuthController.withQuery("/api/auth/x", "a", "1", "b", null, "c", "openid profile&admin=true"))
                .isEqualTo("/api/auth/x?a=1&c=openid+profile%26admin%3Dtrue");
        assertThat(PlatformAuthController.withQuery("/api/auth/x", "a", null, "b", "")).isEqualTo("/api/auth/x");
        assertThatThrownBy(() -> PlatformAuthController.withQuery("/api/auth/x", "a", "bad\nvalue"))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> assertThat(e.getStatusCode().value()).isEqualTo(400));
        assertThatThrownBy(() -> PlatformAuthController.withQuery("/api/auth/x", "a", "x".repeat(600)))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void theQueryParametersTheKernelAcceptsAreRelayed() {
        when(useCase.callAuth(any(), any(), any(), any(), any()))
                .thenReturn(Mono.just(new KernelAuthResult(200, new KernelApiEnvelope(true, null, "ok", null, null))));
        controller.getMeSecurityActivity(10, "Bearer a", null).block();
        controller.getMeContexts("app-1", "Bearer a", null).block();
        controller.getMeConnectedApplicationsPending("app-1", "openid profile", "Bearer a", null).block();
        verify(useCase).callAuth(HttpMethod.GET, "/api/auth/me/security/activity?limit=10", null, "Bearer a", null);
        verify(useCase).callAuth(HttpMethod.GET, "/api/auth/me/contexts?clientId=app-1", null, "Bearer a", null);
        verify(useCase).callAuth(HttpMethod.GET, "/api/auth/me/connected-applications/pending?client_id=app-1&scope=openid+profile", null, "Bearer a", null);
        verify(useCase, never()).callAuth(HttpMethod.POST, "/api/auth/me/contexts", null, "Bearer a", null);
    }
}
