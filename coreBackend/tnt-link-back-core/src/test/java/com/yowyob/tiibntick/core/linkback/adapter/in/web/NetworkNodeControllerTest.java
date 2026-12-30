package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.adapter.in.web.ratelimit.NearbyRateLimiter;
import com.yowyob.tiibntick.core.linkback.application.port.in.ActivateBeaconUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.EndorseNodeUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.GetNetworkNodeProfileUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryNetworkNodesUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryTrustLinksUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.RegisterNetworkNodeUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.UpdateNodeLocationUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.UpdateNodeStatusUseCase;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Verifies the Phase 0 stop-gap on {@code NetworkNodeController#nearby} (audit n6
 * S25, Chantier G — see docs/audits/remediation/phase-0-critical.md): the endpoint
 * must reject the call with HTTP 429 when {@link NearbyRateLimiter} denies it, and
 * proceed normally otherwise.
 *
 * @author Dilane PAFE
 */
@ExtendWith(MockitoExtension.class)
class NetworkNodeControllerTest {

    @Mock RegisterNetworkNodeUseCase registerUseCase;
    @Mock UpdateNodeStatusUseCase updateStatusUseCase;
    @Mock UpdateNodeLocationUseCase updateLocationUseCase;
    @Mock QueryNetworkNodesUseCase queryUseCase;
    @Mock GetNetworkNodeProfileUseCase profileUseCase;
    @Mock ActivateBeaconUseCase beaconUseCase;
    @Mock EndorseNodeUseCase endorseNodeUseCase;
    @Mock QueryTrustLinksUseCase queryTrustLinksUseCase;
    @Mock NearbyRateLimiter nearbyRateLimiter;
    @Mock com.yowyob.tiibntick.core.linkback.application.port.in.NetworkNodeProjectionUseCase projectionUseCase;
    @Mock com.yowyob.tiibntick.core.linkback.application.port.in.ManageNodePrivacyUseCase privacyUseCase;
    @Mock com.yowyob.tiibntick.core.linkback.application.port.in.SearchNetworkNodesUseCase searchUseCase;
    @Mock com.yowyob.tiibntick.core.linkback.application.port.in.QueryNodeRoadLinksUseCase roadLinksUseCase;

    @Mock com.yowyob.tiibntick.core.linkback.application.port.in.KernelContextMapUseCase kernelContextMap;

    @InjectMocks NetworkNodeController controller;

    WebTestClient webTestClient;

    private static final UUID TENANT_ID = UUID.randomUUID();
    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID ACTOR_ID = UUID.randomUUID();
    private static final UUID ORG_ID = UUID.randomUUID();
    private static final UUID AGENCY_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        webTestClient = WebTestClient
                .bindToController(controller)
                .controllerAdvice(new LinkBackExceptionHandler())
                .argumentResolvers(resolvers -> resolvers.addCustomResolver(new CurrentUserArgumentResolver()))
                .build();
    }

    static class CurrentUserArgumentResolver implements org.springframework.web.reactive.result.method.HandlerMethodArgumentResolver {

        @Override
        public boolean supportsParameter(org.springframework.core.MethodParameter parameter) {
            return parameter.hasParameterAnnotation(CurrentUser.class);
        }

        @Override
        public Mono<Object> resolveArgument(
                org.springframework.core.MethodParameter parameter,
                org.springframework.web.reactive.BindingContext bindingContext,
                org.springframework.web.server.ServerWebExchange exchange) {
            return Mono.just(new TntUserIdentity(
                    USER_ID, TENANT_ID, ACTOR_ID, ORG_ID, AGENCY_ID,
                    Set.of("link:read", "link:write"), false));
        }
    }

    @Test
    @DisplayName("GET /nearby returns 200 with results when the rate limiter allows the call")
    void nearbyReturnsResultsWhenAllowed() {
        when(nearbyRateLimiter.tryAcquire(any(), any(), any())).thenReturn(Mono.just(true));
        when(queryUseCase.findWithinBoundingBox(any(), anyDouble(), anyDouble(), anyDouble(), anyDouble(), any()))
                .thenReturn(Flux.just(buildTestNode()));

        webTestClient.get()
                .uri(uriBuilder -> uriBuilder.path("/api/v1/platform/link/nodes/nearby")
                        .queryParam("minLat", "0.0")
                        .queryParam("minLng", "0.0")
                        .queryParam("maxLat", "1.0")
                        .queryParam("maxLng", "1.0")
                        .build())
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(Object.class).hasSize(1);
    }

    @Test
    @DisplayName("GET /nearby returns 429 when the rate limiter denies the call, without querying the repository")
    void nearbyReturns429WhenThrottled() {
        when(nearbyRateLimiter.tryAcquire(any(), any(), any())).thenReturn(Mono.just(false));

        webTestClient.get()
                .uri(uriBuilder -> uriBuilder.path("/api/v1/platform/link/nodes/nearby")
                        .queryParam("minLat", "0.0")
                        .queryParam("minLng", "0.0")
                        .queryParam("maxLat", "1.0")
                        .queryParam("maxLng", "1.0")
                        .build())
                .exchange()
                .expectStatus().isEqualTo(429);
    }

    @Test
    @DisplayName("POST / refuses to register somebody else's actor id: 403, nothing written")
    void registerRefusesSomebodyElse() {
        webTestClient.post().uri("/api/v1/platform/link/nodes")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .bodyValue("{\"refType\":\"DELIVERER\",\"refId\":\"" + UUID.randomUUID() + "\"}")
                .exchange().expectStatus().isForbidden();
        org.mockito.Mockito.verifyNoInteractions(registerUseCase);
    }

    @Test
    @DisplayName("POST / refuses to register a place of the catalogue by hand, even with the caller's own id")
    void registerRefusesCatalogueTypes() {
        webTestClient.post().uri("/api/v1/platform/link/nodes")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .bodyValue("{\"refType\":\"RELAY_POINT\",\"refId\":\"" + USER_ID + "\"}")
                .exchange().expectStatus().isForbidden();
        org.mockito.Mockito.verifyNoInteractions(registerUseCase);
    }

    @Test
    @DisplayName("POST / registers the caller's own node")
    void registerAcceptsOwnNode() {
        when(registerUseCase.register(any())).thenReturn(Mono.just(buildTestNode()));
        webTestClient.post().uri("/api/v1/platform/link/nodes")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .bodyValue("{\"refType\":\"DELIVERER\",\"refId\":\"" + USER_ID + "\"}")
                .exchange().expectStatus().isOk();
    }

    @Test
    @DisplayName("a node changed by somebody who is not its owner answers 403")
    void updatingSomebodyElsesNodeIsForbidden() {
        when(nearbyRateLimiter.tryAcquire(any(String.class), any(), anyInt(), anyLong())).thenReturn(Mono.just(true));
        when(updateLocationUseCase.updateLocation(any(), eq(USER_ID), any(), any(), any(), anyInt()))
                .thenReturn(Mono.error(new com.yowyob.tiibntick.core.linkback.domain.exception.LinkAccessDeniedException("no")));
        webTestClient.put().uri("/api/v1/platform/link/nodes/" + UUID.randomUUID() + "/location")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .bodyValue("{\"latitude\":3.8,\"longitude\":11.5}")
                .exchange().expectStatus().isForbidden();
    }

    @Test
    @DisplayName("GET /me remembers the Kernel organization and agency found in the caller's token")
    void mineClaimsTheKernelContextFromTheToken() {
        when(kernelContextMap.claimKernelContext(TENANT_ID, USER_ID, ORG_ID, AGENCY_ID)).thenReturn(Mono.empty());
        when(queryUseCase.findByRefId(any(), any(), any())).thenReturn(Mono.just(buildTestNode()));
        webTestClient.get().uri("/api/v1/platform/link/nodes/me").exchange().expectStatus().isOk();
        org.mockito.Mockito.verify(kernelContextMap).claimKernelContext(TENANT_ID, USER_ID, ORG_ID, AGENCY_ID);
    }

    @Test
    @DisplayName("GET /kernel-members looks into the caller's own agency (or organization), never into one given by the request")
    void kernelMembersUseTheCallersOwnContext() {
        when(nearbyRateLimiter.tryAcquire(any(), any(), any())).thenReturn(Mono.just(true));
        when(kernelContextMap.membersWithinBoundingBox(any(), any(), any(), anyDouble(), anyDouble(), anyDouble(), anyDouble()))
                .thenReturn(Flux.just(buildTestNode()));
        for (String scope : new String[] {"AGENCY", "ORGANIZATION"}) {
            webTestClient.get().uri(u -> u.path("/api/v1/platform/link/nodes/kernel-members")
                            .queryParam("scope", scope).queryParam("minLat", "3.7").queryParam("minLng", "11.4")
                            .queryParam("maxLat", "3.9").queryParam("maxLng", "11.6")
                            .queryParam("contextId", UUID.randomUUID().toString()).build())
                    .exchange().expectStatus().isOk().expectBody().jsonPath("$.length()").isEqualTo(1);
        }
        org.mockito.Mockito.verify(kernelContextMap).membersWithinBoundingBox(TENANT_ID,
                com.yowyob.tiibntick.core.linkback.domain.model.KernelScope.AGENCY, AGENCY_ID, 3.7, 11.4, 3.9, 11.6);
        org.mockito.Mockito.verify(kernelContextMap).membersWithinBoundingBox(TENANT_ID,
                com.yowyob.tiibntick.core.linkback.domain.model.KernelScope.ORGANIZATION, ORG_ID, 3.7, 11.4, 3.9, 11.6);
    }

    @Test
    @DisplayName("PUT /me/location-sharing passes the caller's own actor and the chosen mode")
    void sharingChoiceIsPerCaller() {
        when(privacyUseCase.setLocationSharing(TENANT_ID, USER_ID, com.yowyob.tiibntick.core.linkback.domain.model.LocationSharing.EXACT))
                .thenReturn(Mono.just(buildTestNode()));
        webTestClient.put().uri("/api/v1/platform/link/nodes/me/location-sharing")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .bodyValue("{\"mode\":\"EXACT\"}")
                .exchange().expectStatus().isOk();
    }

    @Test
    @DisplayName("PUT /me/location-sharing rejects an unknown mode with 400")
    void sharingModeIsValidated() {
        webTestClient.put().uri("/api/v1/platform/link/nodes/me/location-sharing")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .bodyValue("{\"mode\":\"EVERYONE\"}")
                .exchange().expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("moving a node too often answers 429 and does not move it")
    void locationUpdatesAreRateLimited() {
        when(nearbyRateLimiter.tryAcquire(any(String.class), any(), anyInt(), anyLong())).thenReturn(Mono.just(false));
        webTestClient.put().uri("/api/v1/platform/link/nodes/" + UUID.randomUUID() + "/location")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .bodyValue("{\"latitude\":3.8,\"longitude\":11.5}")
                .exchange().expectStatus().isEqualTo(429);
    }

    @Test
    @DisplayName("GET /search passes the text, the kinds and the viewer; unknown kinds are ignored")
    void searchPassesItsArguments() {
        when(searchUseCase.search(eq(TENANT_ID), any(), eq("bastos"),
                eq(java.util.Set.of(NodeRefType.RELAY_POINT, NodeRefType.AGENCY_HUB)), eq(7)))
                .thenReturn(Flux.just(buildTestNode()));
        webTestClient.get().uri("/api/v1/platform/link/nodes/search?q=bastos&kinds=relay_point,agency_hub,nonsense&limit=7")
                .exchange().expectStatus().isOk().expectBodyList(Object.class).hasSize(1);
    }

    @Test
    @DisplayName("GET /{a}/road-link/{b} answers distance, duration and a path of [lat, lng] pairs")
    void roadLinkIsAnswered() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        when(roadLinksUseCase.roadLink(eq(TENANT_ID), any(), eq(a), eq(b), eq("MOTORCYCLE"))).thenReturn(Mono.just(
                new com.yowyob.tiibntick.core.linkback.domain.model.RoadLink(a, b, "MOTORCYCLE", 1234.5, 300,
                        java.util.List.of(GeoPoint.of(3.8, 11.5), GeoPoint.of(3.9, 11.6)))));
        webTestClient.get().uri("/api/v1/platform/link/nodes/" + a + "/road-link/" + b + "?mode=MOTORCYCLE")
                .exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.distanceMeters").isEqualTo(1234.5)
                .jsonPath("$.durationSeconds").isEqualTo(300)
                .jsonPath("$.path[1][0]").isEqualTo(3.9)
                .jsonPath("$.path[1][1]").isEqualTo(11.6);
    }

    @Test
    @DisplayName("an unreadable travel mode answers 400, not 500")
    void unknownModeIs400() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        when(roadLinksUseCase.roadLink(any(), any(), any(), any(), eq("TRAIN")))
                .thenReturn(Mono.error(new IllegalArgumentException("Unknown travel mode: TRAIN")));
        webTestClient.get().uri("/api/v1/platform/link/nodes/" + a + "/road-link/" + b + "?mode=TRAIN")
                .exchange().expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("when the routing service has no road, the answer is 502")
    void noRoadIs502() {
        when(roadLinksUseCase.roadLink(any(), any(), any(), any(), any()))
                .thenReturn(Mono.error(new com.yowyob.tiibntick.core.linkback.domain.exception.RoadRouteUnavailableException("none")));
        webTestClient.get().uri("/api/v1/platform/link/nodes/" + UUID.randomUUID() + "/road-link/" + UUID.randomUUID())
                .exchange().expectStatus().isEqualTo(502);
    }

    private NetworkNode buildTestNode() {
        Instant now = Instant.now();
        return NetworkNode.builder()
                .id(UUID.randomUUID())
                .tenantId(TENANT_ID)
                .refType(NodeRefType.AGENCY)
                .refId(UUID.randomUUID())
                .status(NodeStatus.ONLINE)
                .trustScore(0)
                .gamificationLevel(1)
                .communityScore(0)
                .lastKnownLocation(GeoPoint.of(0.5, 0.5))
                .badges(Set.of())
                .zoneTransitionCount(0)
                .polVerified(false)
                .polPeerCount(0)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }
}
