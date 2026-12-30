package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.CourierSearchStore;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Next courier search: bounded, rate limited, never a contact (D-344)")
class CourierSearchServiceTest {

    private final RelayPointAccessGuard guard = mock(RelayPointAccessGuard.class);
    private final CourierSearchStore store = mock(CourierSearchStore.class);
    private final CourierSearchService service = new CourierSearchService(guard, store);
    private final UUID relay = UUID.randomUUID();
    private final TntSecurityContext ctx = mock(TntSecurityContext.class);

    private void allowed() {
        when(ctx.userId()).thenReturn(UUID.randomUUID());
        when(guard.requireOnPoint(any(), any(), any())).thenReturn(Mono.just(new GofpRelayPoint()));
        when(store.byName(anyString(), anyInt())).thenReturn(Flux.empty());
    }

    @Test
    @DisplayName("a query of thousands of characters is refused before any lookup")
    void tooLong() {
        assertThatThrownBy(() -> service.search(relay, ctx, "a".repeat(5000)).collectList().block())
                .isInstanceOf(CodedStatusException.class).hasMessageContaining("dépasse");
        verify(store, never()).byName(anyString(), anyInt());
    }

    @Test
    @DisplayName("a counter user can search 30 times a minute, not more (no listing of couriers by phone)")
    void rateLimited() {
        allowed();
        for (int i = 0; i < CourierSearchService.PER_MINUTE; i++) {
            assertThat(service.search(relay, ctx, "Awa").collectList().block()).isEmpty();
        }
        assertThatThrownBy(() -> service.search(relay, ctx, "Awa").collectList().block())
                .isInstanceOf(CodedStatusException.class).hasMessageContaining("Trop de recherches");
    }
}
