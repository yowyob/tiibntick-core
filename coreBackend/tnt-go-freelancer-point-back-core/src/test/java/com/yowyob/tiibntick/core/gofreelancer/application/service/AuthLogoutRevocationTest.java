package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.roles.application.port.out.IPermissionChangeNotifier;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.test.StepVerifier;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** D-385 (IDF-M-002): the Go logout revokes the session at the Kernel and empties the person's permission caches. */
@DisplayName("D-385 — déconnexion Go : révocation Kernel et caches")
class AuthLogoutRevocationTest {

    private MockWebServer auth;
    private final IPermissionChangeNotifier notifier = mock(IPermissionChangeNotifier.class);
    private AuthApplicationService service;
    private final UUID tenant = UUID.randomUUID();
    private final UUID person = UUID.randomUUID();

    @BeforeEach
    void start() throws Exception {
        auth = new MockWebServer();
        auth.start();
        service = new AuthApplicationService(WebClient.builder(), mock(GofpUserRepository.class),
                new StaticListableBeanFactory(Map.of("n", notifier)).getBeanProvider(IPermissionChangeNotifier.class));
        ReflectionTestUtils.setField(service, "authBaseUrl", auth.url("/").toString().replaceAll("/$", ""));
        ReflectionTestUtils.setField(service, "platformClientId", "go-client");
        ReflectionTestUtils.setField(service, "platformApiKey", "go-key");
    }

    @AfterEach
    void stop() throws Exception {
        auth.shutdown();
    }

    private TntUserIdentity user() {
        return new TntUserIdentity(person, tenant, null, null, null, java.util.Set.of(), false);
    }

    @Test
    @DisplayName("the refresh token and the access token go to the Kernel's logout, and the caches are emptied")
    void revokesAndEvicts() throws Exception {
        auth.enqueue(new MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody("{\"success\":true}"));

        StepVerifier.create(service.logout(user(), "access-jwt", "refresh-jwt")).verifyComplete();

        RecordedRequest sent = auth.takeRequest(5, TimeUnit.SECONDS);
        assertThat(sent.getMethod()).isEqualTo("POST");
        assertThat(sent.getPath()).isEqualTo("/api/v1/auth/logout");
        assertThat(sent.getHeader("Authorization")).isEqualTo("Bearer access-jwt");
        assertThat(sent.getHeader("X-Client-Id")).isEqualTo("go-client");
        assertThat(sent.getBody().readUtf8()).contains("\"refreshToken\":\"refresh-jwt\"");
        verify(notifier).notifyChanged(tenant, person);
    }

    @Test
    @DisplayName("a Kernel that refuses is a 502 for the client, and the caches were emptied anyway")
    void kernelRefusal() {
        auth.enqueue(new MockResponse().setResponseCode(500));

        StepVerifier.create(service.logout(user(), "access-jwt", null))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(502))
                .verify();
        verify(notifier).notifyChanged(tenant, person);
    }
}
