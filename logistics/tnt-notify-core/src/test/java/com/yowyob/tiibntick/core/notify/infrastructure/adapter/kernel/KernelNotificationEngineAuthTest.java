package com.yowyob.tiibntick.core.notify.infrastructure.adapter.kernel;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import com.yowyob.tiibntick.core.notify.infrastructure.adapter.kernel.dto.SendNotificationRequestDto;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;

/**
 * Found live on 2026-12-15: the Kernel notification engine answered 403 to every send made with the platform API key
 * alone, so no e-mail left. The engine calls must carry the service account's session, like the in-app writes.
 */
class KernelNotificationEngineAuthTest {

    private static final String TENANT = "5b1f6e2a-9999-4c3a-9a2a-0000000000aa";
    private static final String ORG = "5b1f6e2a-9999-4c3a-9a2a-0000000000bb";
    private static WireMockServer wireMock;

    @BeforeAll
    static void start() {
        wireMock = new WireMockServer(0);
        wireMock.start();
        wireMock.stubFor(post(urlEqualTo("/api/notifications/deliveries")).willReturn(aResponse().withStatus(200)
                .withHeader("Content-Type", "application/json").withBody("{\"id\":\"" + UUID.randomUUID() + "\",\"status\":\"SENT\"}")));
    }

    @AfterAll
    static void stop() {
        wireMock.stop();
    }

    @Test
    void aSendCarriesTheServiceAccountSessionWhenThereIsOne() {
        WebClient plain = WebClient.builder().baseUrl(wireMock.baseUrl()).build();
        WebClient serviceAccount = WebClient.builder().baseUrl(wireMock.baseUrl())
                .defaultHeader("Authorization", "Bearer service-session").build();
        KernelNotificationClient client = new KernelNotificationClient(plain, new NotifyProperties());
        client.setKernelServiceAccountWebClient(serviceAccount);

        client.send(TENANT, ORG, new SendNotificationRequestDto(UUID.randomUUID(), "a@b.c", "EMAIL", null, "s", "b",
                null, null)).block();

        wireMock.verify(postRequestedFor(urlEqualTo("/api/notifications/deliveries"))
                .withHeader("Authorization", equalTo("Bearer service-session")));
    }

    @Test
    void theProbeSendsOnlyTheHeadersItIsGivenAndReportsARefusalInsteadOfFailing() {
        wireMock.stubFor(post(urlEqualTo("/api/notifications/deliveries")).atPriority(1)
                .withHeader("X-Organization-Id", com.github.tomakehurst.wiremock.client.WireMock.matching(".*"))
                .willReturn(aResponse().withStatus(403).withBody("{\"code\":\"ACCESS_DENIED\"}")));
        WebClient plain = WebClient.builder().baseUrl(wireMock.baseUrl()).build();
        KernelNotificationClient client = new KernelNotificationClient(plain, new NotifyProperties());
        SendNotificationRequestDto req = new SendNotificationRequestDto(UUID.randomUUID(), "a@b.c", "EMAIL", null, "s", "b",
                null, null);

        String refused = client.probeSend(false, TENANT, ORG, req).block();
        String accepted = client.probeSend(false, null, null, req).block();

        org.assertj.core.api.Assertions.assertThat(refused).startsWith("403").contains("ACCESS_DENIED");
        org.assertj.core.api.Assertions.assertThat(accepted).startsWith("200");
        wireMock.verify(postRequestedFor(urlEqualTo("/api/notifications/deliveries"))
                .withoutHeader("X-Tenant-Id"));
    }
}
