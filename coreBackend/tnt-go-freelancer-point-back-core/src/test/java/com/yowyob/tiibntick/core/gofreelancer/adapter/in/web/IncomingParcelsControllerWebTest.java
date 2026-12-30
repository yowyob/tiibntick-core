package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.IncomingParcelsUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.IncomingParcelsUseCase.Arrival;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.IncomingParcelsUseCase.IncomingPage;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.IncomingParcelsUseCase.IncomingParcel;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

@DisplayName("Parcels sent to me — web (LA-1ter, D-310)")
class IncomingParcelsControllerWebTest {

    private final UUID user = UUID.randomUUID(), tenant = UUID.randomUUID(), delivery = UUID.randomUUID(),
            need = UUID.randomUUID(), relay = UUID.randomUUID();
    private final IncomingParcelsUseCase incoming = mock(IncomingParcelsUseCase.class);

    private WebTestClient web(TntSecurityContext ctx) {
        return WebTestClient.bindToController(new IncomingParcelsController(incoming))
                .controllerAdvice(new GlobalExceptionHandler())
                .argumentResolvers(cfg -> cfg.addCustomResolver(new GofpDeliveryControllerOwnershipTest.FixedContextResolver(ctx)))
                .build();
    }

    private IncomingPage page() {
        return new IncomingPage(List.of(new IncomingParcel(delivery, need, "AT_RELAY", "Livres", "TNT-1",
                new Arrival(Arrival.RELAY_POINT, relay, "Chez Awa"), Instant.parse("2026-12-30T10:00:00Z"), "Awa Mballa",
                "TO_EXPECT")), 0, 20, false);
    }

    @Test
    @DisplayName("the caller's person and space are asked; the answer is the page, never cached, with no code field")
    void listsForTheCaller() {
        when(incoming.incoming(user, tenant, 0, 20)).thenReturn(Mono.just(page()));

        web(TntSecurityContext.builder().userId(user).tenantId(tenant).build())
                .get().uri("/api/v1/parcel-codes/incoming").exchange()
                .expectStatus().isOk().expectHeader().valueMatches("Cache-Control", ".*no-store.*")
                .expectBody()
                .jsonPath("$.items[0].deliveryId").isEqualTo(delivery.toString())
                .jsonPath("$.items[0].state").isEqualTo("AT_RELAY")
                .jsonPath("$.items[0].arrival.label").isEqualTo("Chez Awa")
                .jsonPath("$.items[0].deliveryCode").isEqualTo("TO_EXPECT")
                .jsonPath("$.items[0].code").doesNotExist()
                .jsonPath("$.hasMore").isEqualTo(false);
    }

    @Test
    @DisplayName("page and size are passed on as asked")
    void paginationIsPassedOn() {
        when(incoming.incoming(user, tenant, 3, 7)).thenReturn(Mono.just(new IncomingPage(List.of(), 3, 7, false)));

        web(TntSecurityContext.builder().userId(user).tenantId(tenant).build())
                .get().uri("/api/v1/parcel-codes/incoming?page=3&size=7").exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.items").isEmpty().jsonPath("$.page").isEqualTo(3);
    }

    @Test
    @DisplayName("an account without a parcel gets 200 and an empty list, not 404")
    void emptyIsNotNotFound() {
        when(incoming.incoming(user, tenant, 0, 20)).thenReturn(Mono.just(new IncomingPage(List.of(), 0, 20, false)));

        web(TntSecurityContext.builder().userId(user).tenantId(tenant).build())
                .get().uri("/api/v1/parcel-codes/incoming").exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.items").isEmpty();
    }

    @Test
    @DisplayName("without an authenticated person the answer is 401 and nothing is read")
    void anonymousIsRefused() {
        web(TntSecurityContext.builder().build()).get().uri("/api/v1/parcel-codes/incoming").exchange()
                .expectStatus().isUnauthorized();

        verify(incoming, never()).incoming(any(), any(), anyInt(), anyInt());
    }
}
