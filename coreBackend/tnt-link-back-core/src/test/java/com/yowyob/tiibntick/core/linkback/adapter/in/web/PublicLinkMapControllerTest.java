package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.ratelimit.NearbyRateLimiter;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryNetworkAlertsUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryNetworkNodesUseCase;
import com.yowyob.tiibntick.core.linkback.domain.model.AlertSeverity;
import com.yowyob.tiibntick.core.linkback.domain.model.AlertType;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkAlert;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeViewer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("Public Link map (visitors)")
class PublicLinkMapControllerTest {

    private static final UUID TENANT = UUID.randomUUID();
    private final QueryNetworkNodesUseCase nodes = mock(QueryNetworkNodesUseCase.class);
    private final QueryNetworkAlertsUseCase alerts = mock(QueryNetworkAlertsUseCase.class);
    private final NearbyRateLimiter limiter = mock(NearbyRateLimiter.class);

    private WebTestClient client(String tenant) {
        return WebTestClient.bindToController(new PublicLinkMapController(nodes, alerts, limiter, tenant))
                .controllerAdvice(new LinkBackExceptionHandler()).build();
    }

    private static final String NODES = "/api/v1/platform/link/public/nodes?minLat=3&minLng=11&maxLat=4&maxLng=12";

    @Test
    @DisplayName("with no public tenant configured, the public map is off: 503, nothing queried")
    void offWhenNotConfigured() {
        client("").get().uri(NODES).exchange().expectStatus().isEqualTo(503);
        verifyNoInteractions(nodes);
    }

    @Test
    @DisplayName("a visitor is served as a visitor, and the answer carries no actor id and no author")
    void visitorSeesNoIdentity() {
        when(limiter.tryAcquire(any(String.class), any(), anyInt(), anyLong())).thenReturn(Mono.just(true));
        NetworkNode person = NetworkNode.project(TENANT, NodeRefType.DELIVERER, UUID.randomUUID(), null,
                GeoPoint.of(3.8, 11.5), NodeStatus.ONLINE, null);
        when(nodes.findWithinBoundingBox(eq(TENANT), anyDouble(), anyDouble(), anyDouble(), anyDouble(), eq(NodeViewer.visitor())))
                .thenReturn(Flux.just(person));
        String body = new String(client(TENANT.toString()).get().uri(NODES).exchange().expectStatus().isOk()
                .expectBody().returnResult().getResponseBody());
        org.assertj.core.api.Assertions.assertThat(body)
                .contains("\"kind\":\"DELIVERER\"").contains("\"approximate\":true")
                .doesNotContain(person.getRefId().toString()).doesNotContain("refId").doesNotContain("trustScore");
    }

    @Test
    @DisplayName("public alerts never say who reported them")
    void alertsHaveNoAuthor() {
        when(limiter.tryAcquire(any(String.class), any(), anyInt(), anyLong())).thenReturn(Mono.just(true));
        UUID reporter = UUID.randomUUID();
        NetworkAlert alert = NetworkAlert.report(TENANT, reporter, AlertType.FLOODING, "d", GeoPoint.of(3.8, 11.5), AlertSeverity.HIGH);
        when(alerts.findActiveNearby(eq(TENANT), any(), anyDouble())).thenReturn(Flux.just(alert));
        String body = new String(client(TENANT.toString()).get()
                .uri("/api/v1/platform/link/public/alerts/nearby?lat=3.8&lng=11.5").exchange().expectStatus().isOk()
                .expectBody().returnResult().getResponseBody());
        org.assertj.core.api.Assertions.assertThat(body).contains("FLOODING").doesNotContain(reporter.toString()).doesNotContain("reporterId");
    }

    @Test
    @DisplayName("too many requests from one address: 429, nothing queried")
    void throttledPerAddress() {
        when(limiter.tryAcquire(any(String.class), any(), anyInt(), anyLong())).thenReturn(Mono.just(false));
        client(TENANT.toString()).get().uri(NODES).exchange().expectStatus().isEqualTo(429);
        verifyNoInteractions(nodes);
    }
}
