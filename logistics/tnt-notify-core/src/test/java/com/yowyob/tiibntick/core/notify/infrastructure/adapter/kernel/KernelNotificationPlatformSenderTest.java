package com.yowyob.tiibntick.core.notify.infrastructure.adapter.kernel;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import com.yowyob.tiibntick.core.notify.infrastructure.adapter.kernel.dto.SendNotificationRequestDto;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * D-428 — the Kernel gives a BACKEND with no user behind it {@code POST /api/notifications/platform-deliveries}
 * ({@code PlatformNotificationSenderPolicy}): the platform API key, NO bearer (it refuses the route when a user is
 * behind the call), the recipient's space in {@code X-Tenant-Id} and no organization.
 */
@DisplayName("Kernel notifications sent as a platform backend")
class KernelNotificationPlatformSenderTest {

    private static final String TENANT = "11111111-1111-1111-1111-111111111111";
    private static final String OTHER_TENANT = "5b1f6e2a-9999-4c3a-9a2a-0000000000aa";
    private static final String ORG = "5b1f6e2a-9999-4c3a-9a2a-0000000000bb";

    private WireMockServer wireMock;
    private NotifyProperties properties;
    private KernelNotificationClient client;

    @BeforeEach
    void start() {
        wireMock = new WireMockServer(0);
        wireMock.start();
        wireMock.stubFor(post(urlEqualTo("/api/notifications/platform-deliveries")).willReturn(aResponse().withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"id\":\"" + UUID.randomUUID() + "\",\"status\":\"SENT\"}")));
        wireMock.stubFor(post(urlEqualTo("/api/notifications/deliveries")).willReturn(aResponse().withStatus(200)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"id\":\"" + UUID.randomUUID() + "\",\"status\":\"SENT\"}")));
        properties = new NotifyProperties();
        properties.getKernel().setPlatformSender(NotifyProperties.Kernel.PlatformSenderMode.ON);
        properties.getKernel().setDefaultTenantId(TENANT);
        WebClient plain = WebClient.builder().baseUrl(wireMock.baseUrl()).defaultHeader("X-Api-Key", "key")
                .defaultHeader("X-Client-Id", "tnt-backend").build();
        WebClient serviceAccount = WebClient.builder().baseUrl(wireMock.baseUrl())
                .defaultHeader("Authorization", "Bearer service-session").build();
        client = new KernelNotificationClient(plain, properties);
        client.setKernelServiceAccountWebClient(serviceAccount);
    }

    @AfterEach
    void stop() {
        wireMock.stop();
    }

    private static SendNotificationRequestDto email() {
        return new SendNotificationRequestDto(UUID.randomUUID(), "a@b.c", "EMAIL", null, "s", "b", null, null);
    }

    @Test
    @DisplayName("a send goes to platform-deliveries with the API key, the tenant, and neither bearer nor organization")
    void sendsAsAPlatformBackend() {
        client.send(OTHER_TENANT, ORG, email()).block();

        wireMock.verify(1, postRequestedFor(urlEqualTo("/api/notifications/platform-deliveries"))
                .withHeader("X-Api-Key", equalTo("key"))
                .withHeader("X-Client-Id", equalTo("tnt-backend"))
                .withHeader("X-Tenant-Id", equalTo(OTHER_TENANT))
                .withoutHeader("Authorization")
                .withoutHeader("X-Organization-Id"));
        wireMock.verify(0, postRequestedFor(urlEqualTo("/api/notifications/deliveries")));
    }

    @Test
    @DisplayName("without a tenant the configured default one is used, else the platform's unique tenant")
    void tenantFallback() {
        properties.getKernel().setDefaultTenantId(OTHER_TENANT);
        client.send(null, null, email()).block();
        wireMock.verify(1, postRequestedFor(urlEqualTo("/api/notifications/platform-deliveries"))
                .withHeader("X-Tenant-Id", equalTo(OTHER_TENANT)));

        properties.getKernel().setDefaultTenantId(null);
        client.send(null, null, email()).block();
        wireMock.verify(1, postRequestedFor(urlEqualTo("/api/notifications/platform-deliveries"))
                .withHeader("X-Tenant-Id", equalTo(com.yowyob.tiibntick.common.tenant.PlatformTenant.id().toString())));
        assertThat(client.platformTenant("  ")).isEqualTo(com.yowyob.tiibntick.common.tenant.PlatformTenant.id().toString());
    }

    @Test
    @DisplayName("an in-app message is sent the same way, never with the service account")
    void inAppAsPlatform() {
        client.sendInApp(new SendNotificationRequestDto(UUID.randomUUID(), null, "IN_APP", null, "s", "b", null, null)).block();
        wireMock.verify(1, postRequestedFor(urlEqualTo("/api/notifications/platform-deliveries"))
                .withoutHeader("Authorization"));
        wireMock.verify(0, postRequestedFor(urlEqualTo("/api/notifications/deliveries")));
    }

    @Test
    @DisplayName("with the mode off, the engine route and the service account are kept")
    void modeOffKeepsTheEngineRoute() {
        properties.getKernel().setPlatformSender(NotifyProperties.Kernel.PlatformSenderMode.OFF);
        client.send(TENANT, ORG, email()).block();
        wireMock.verify(1, postRequestedFor(urlEqualTo("/api/notifications/deliveries"))
                .withHeader("Authorization", equalTo("Bearer service-session")));
        wireMock.verify(0, postRequestedFor(urlEqualTo("/api/notifications/platform-deliveries")));
    }

    private void refusePlatformRoute(int status) {
        wireMock.stubFor(post(urlEqualTo("/api/notifications/platform-deliveries")).atPriority(1)
                .willReturn(aResponse().withStatus(status).withBody("{\"code\":\"ACCESS_DENIED\"}")));
    }

    @Test
    @DisplayName("AUTO: the platform route is used while the Kernel accepts it")
    void autoUsesThePlatformRoute() {
        properties.getKernel().setPlatformSender(NotifyProperties.Kernel.PlatformSenderMode.AUTO);
        client.send(TENANT, ORG, email()).block();
        wireMock.verify(1, postRequestedFor(urlEqualTo("/api/notifications/platform-deliveries")));
        wireMock.verify(0, postRequestedFor(urlEqualTo("/api/notifications/deliveries")));
        assertThat(client.platformSenderState()).containsEntry("mode", "AUTO").containsEntry("state", "ACCEPTED");
    }

    @Test
    @DisplayName("AUTO: a 403 from the platform route falls back to the engine route, and the route is not asked again before the delay")
    void autoFallsBackThenRetries() {
        properties.getKernel().setPlatformSender(NotifyProperties.Kernel.PlatformSenderMode.AUTO);
        properties.getKernel().setPlatformSenderRetryAfter(java.time.Duration.ofMinutes(5));
        var now = new java.util.concurrent.atomic.AtomicReference<>(java.time.Instant.parse("2027-01-02T10:00:00Z"));
        client.setClock(new java.time.Clock() {
            @Override public java.time.ZoneId getZone() { return java.time.ZoneOffset.UTC; }
            @Override public java.time.Clock withZone(java.time.ZoneId z) { return this; }
            @Override public java.time.Instant instant() { return now.get(); }
        });
        refusePlatformRoute(403);

        client.send(TENANT, ORG, email()).block();
        wireMock.verify(1, postRequestedFor(urlEqualTo("/api/notifications/platform-deliveries")));
        wireMock.verify(1, postRequestedFor(urlEqualTo("/api/notifications/deliveries"))
                .withHeader("Authorization", equalTo("Bearer service-session")));
        assertThat(client.platformSenderState()).containsEntry("state", "REFUSED").containsKey("retryAt");

        // within the delay: straight to the engine route, the platform route is not asked
        now.set(now.get().plusSeconds(120));
        client.send(TENANT, ORG, email()).block();
        wireMock.verify(1, postRequestedFor(urlEqualTo("/api/notifications/platform-deliveries")));
        wireMock.verify(2, postRequestedFor(urlEqualTo("/api/notifications/deliveries")));

        // the Kernel now lists the client: after the delay the platform route is tried again and the mode flips by itself
        wireMock.removeStub(wireMock.getStubMappings().stream()
                .filter(m -> m.getPriority() != null && m.getPriority() == 1).findFirst().orElseThrow());
        now.set(now.get().plusSeconds(400));
        client.send(TENANT, ORG, email()).block();
        wireMock.verify(2, postRequestedFor(urlEqualTo("/api/notifications/platform-deliveries")));
        wireMock.verify(2, postRequestedFor(urlEqualTo("/api/notifications/deliveries")));
        assertThat(client.platformSenderState()).containsEntry("state", "ACCEPTED");
    }

    @Test
    @DisplayName("AUTO: a Kernel build without the platform route (404) falls back too")
    void autoFallsBackWhenTheRouteIsMissing() {
        properties.getKernel().setPlatformSender(NotifyProperties.Kernel.PlatformSenderMode.AUTO);
        refusePlatformRoute(404);
        client.send(TENANT, ORG, email()).block();
        wireMock.verify(1, postRequestedFor(urlEqualTo("/api/notifications/deliveries")));
    }

    @Test
    @DisplayName("AUTO: an error other than a 401/403/404/405 is the Kernel's answer about the message and is not turned into a fallback")
    void autoDoesNotMaskOtherErrors() {
        properties.getKernel().setPlatformSender(NotifyProperties.Kernel.PlatformSenderMode.AUTO);
        refusePlatformRoute(400);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> client.send(TENANT, ORG, email()).block())
                .isInstanceOf(Exception.class);
        wireMock.verify(0, postRequestedFor(urlEqualTo("/api/notifications/deliveries")));
    }

    @Test
    @DisplayName("ON: a refusal is reported, never replaced by the engine route")
    void onNeverFallsBack() {
        refusePlatformRoute(403);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> client.send(TENANT, ORG, email()).block())
                .isInstanceOf(Exception.class);
        wireMock.verify(0, postRequestedFor(urlEqualTo("/api/notifications/deliveries")));
    }

    @Test
    @DisplayName("the probe reports the Kernel's refusal instead of failing")
    void probeReportsARefusal() {
        wireMock.stubFor(post(urlEqualTo("/api/notifications/platform-deliveries")).atPriority(1)
                .willReturn(aResponse().withStatus(403).withBody("{\"code\":\"ACCESS_DENIED\"}")));
        assertThat(client.probePlatformSend(TENANT, email()).block()).startsWith("403").contains("ACCESS_DENIED");
    }
}
