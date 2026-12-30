package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.realtime.application.port.out.ISseEmitter;
import com.yowyob.tiibntick.core.realtime.domain.model.BroadcastTopic;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;

/**
 * The live stream carries only the caller's tenant, names events by kind, and refuses bad tile lists.
 *
 * @author MANFOUO Braun
 */
@ExtendWith(MockitoExtension.class)
class LinkLiveControllerTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID OTHER_TENANT = UUID.randomUUID();
    private static final UUID CALLER = UUID.randomUUID();

    @Mock ISseEmitter sseEmitter;
    LinkLiveController controller;
    WebTestClient client;

    @BeforeEach
    void setUp() {
        controller = new LinkLiveController(sseEmitter, new ObjectMapper());
        client = WebTestClient.bindToController(controller)
                .controllerAdvice(new LinkBackExceptionHandler())
                .argumentResolvers(r -> r.addCustomResolver(new UserResolver()))
                .build();
    }

    static class UserResolver implements org.springframework.web.reactive.result.method.HandlerMethodArgumentResolver {
        @Override public boolean supportsParameter(org.springframework.core.MethodParameter p) { return p.hasParameterAnnotation(CurrentUser.class); }
        @Override public Mono<Object> resolveArgument(org.springframework.core.MethodParameter p,
                org.springframework.web.reactive.BindingContext b, org.springframework.web.server.ServerWebExchange e) {
            return Mono.just(new TntUserIdentity(CALLER, TENANT, UUID.randomUUID(), null, null, Set.of("link:read"), false));
        }
    }

    @Test
    @DisplayName("forwards node and alert events of the caller's tenant, drops other tenants and garbage")
    void filtersByTenantAndNamesEvents() {
        String node = "{\"nodeId\":\"" + UUID.randomUUID() + "\",\"tenantId\":\"" + TENANT + "\",\"latitude\":3.8,\"longitude\":11.5}";
        String alert = "{\"id\":\"" + UUID.randomUUID() + "\",\"tenantId\":\"" + TENANT + "\",\"type\":\"POTHOLE\"}";
        String foreign = "{\"nodeId\":\"" + UUID.randomUUID() + "\",\"tenantId\":\"" + OTHER_TENANT + "\"}";
        lenient().when(sseEmitter.subscribe(any(BroadcastTopic.class)))
                .thenReturn(Flux.just(node, foreign, "not json", alert));

        Flux<ServerSentEvent<String>> body = client.get().uri("/api/v1/platform/link/live?tiles=kpt1")
                .accept(MediaType.TEXT_EVENT_STREAM)
                .exchange().expectStatus().isOk()
                .returnResult(new ParameterizedTypeReference<ServerSentEvent<String>>() { }).getResponseBody();

        StepVerifier.create(body.filter(e -> !"heartbeat".equals(e.event())).take(2))
                .assertNext(e -> assertThat(e.event()).isEqualTo("node"))
                .assertNext(e -> assertThat(e.event()).isEqualTo("alert"))
                .expectComplete().verify(Duration.ofSeconds(5));
    }

    @Test
    @DisplayName("D-320: a sanction's removal and restoration are named removed / restored, without the owner id, and never sent to the owner")
    void removedAndRestoredEvents() {
        UUID node = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();
        String removed = "{\"kind\":\"NODE_REMOVED\",\"tenantId\":\"" + TENANT + "\",\"nodeId\":\"" + node + "\",\"entityType\":\"DELIVERER\",\"ownerId\":\"" + stranger + "\",\"latitude\":3.8,\"longitude\":11.5}";
        String restored = "{\"kind\":\"ALERT_RESTORED\",\"tenantId\":\"" + TENANT + "\",\"alertId\":\"" + node + "\",\"ownerId\":\"" + stranger + "\"}";
        String mine = "{\"kind\":\"NODE_REMOVED\",\"tenantId\":\"" + TENANT + "\",\"nodeId\":\"" + UUID.randomUUID() + "\",\"ownerId\":\"" + CALLER + "\"}";
        String foreign = "{\"kind\":\"NODE_REMOVED\",\"tenantId\":\"" + OTHER_TENANT + "\",\"nodeId\":\"" + UUID.randomUUID() + "\"}";
        String unknownKind = "{\"kind\":\"SOMETHING\",\"tenantId\":\"" + TENANT + "\"}";
        lenient().when(sseEmitter.subscribe(any(BroadcastTopic.class)))
                .thenReturn(Flux.just(removed, mine, foreign, unknownKind, restored));

        Flux<ServerSentEvent<String>> body = client.get().uri("/api/v1/platform/link/live?tiles=kpt1")
                .accept(MediaType.TEXT_EVENT_STREAM)
                .exchange().expectStatus().isOk()
                .returnResult(new ParameterizedTypeReference<ServerSentEvent<String>>() { }).getResponseBody();

        StepVerifier.create(body.filter(e -> !"heartbeat".equals(e.event())).take(2))
                .assertNext(e -> {
                    assertThat(e.event()).isEqualTo("removed");
                    assertThat(e.data()).contains(node.toString(), "NODE_REMOVED").doesNotContain("ownerId", stranger.toString());
                })
                .assertNext(e -> {
                    assertThat(e.event()).isEqualTo("restored");
                    assertThat(e.data()).contains("ALERT_RESTORED").doesNotContain("ownerId");
                })
                .expectComplete().verify(Duration.ofSeconds(5));
    }

    @Test
    @DisplayName("rejects a missing, malformed or oversized tile list with 400")
    void rejectsBadTiles() {
        client.get().uri("/api/v1/platform/link/live?tiles=").exchange().expectStatus().isBadRequest();
        client.get().uri("/api/v1/platform/link/live?tiles=ABC!").exchange().expectStatus().isBadRequest();
        client.get().uri("/api/v1/platform/link/live?tiles=ail").exchange().expectStatus().isBadRequest(); // a, i, l are not geohash letters
        String alphabet = "0123456789bcdefghjkmnpqrstuvwxyz";
        String many = String.join(",", java.util.stream.IntStream.range(0, 25).mapToObj(i -> "k" + alphabet.charAt(i)).toList());
        client.get().uri("/api/v1/platform/link/live?tiles=" + many).exchange().expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("parseTiles de-duplicates, lower-cases and caps the list")
    void parseTilesNormalises() {
        assertThat(LinkLiveController.parseTiles("KPT1, kpt1,kpt2")).containsExactly("kpt1", "kpt2");
        assertThatThrownBy(() -> LinkLiveController.parseTiles(null)).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
    }
}
