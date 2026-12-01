package com.yowyob.tiibntick.core.geo.application.service;

import com.yowyob.tiibntick.core.geo.application.port.out.IRelayHubRepository;
import com.yowyob.tiibntick.core.geo.application.port.out.IRoadNodeRepository;
import com.yowyob.tiibntick.core.geo.domain.exception.GeoNotFoundException;
import com.yowyob.tiibntick.core.geo.domain.exception.RelayHubStateException;
import com.yowyob.tiibntick.core.geo.domain.model.HubStatus;
import com.yowyob.tiibntick.core.geo.domain.model.RelayHub;
import com.yowyob.tiibntick.core.geo.domain.model.RoadNodeId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

/** D-189 — the service only uses the atomic statements; a refusal says whether the hub is unknown or full. */
@DisplayName("D-189 — relay hub place reservation (service)")
class RelayHubSlotReservationTest {

    private final IRelayHubRepository repository = mock(IRelayHubRepository.class);
    private final RelayHubService service = new RelayHubService(repository, mock(IRoadNodeRepository.class));
    private final UUID tenant = UUID.randomUUID();
    private final UUID hubId = UUID.randomUUID();

    private RelayHub hub(int occupancy, int capacity, HubStatus status) {
        return RelayHub.rehydrate(hubId, tenant, null, RoadNodeId.generate(), capacity, occupancy, "op", status,
                Instant.now(), Instant.now());
    }

    @Test
    void reserved_returnsTheHubAfterTheStatement() {
        when(repository.reserveSlot(hubId, tenant)).thenReturn(Mono.just(hub(1, 1, HubStatus.FULL)));
        StepVerifier.create(service.reserveSlot(hubId, tenant)).expectNextMatches(h -> h.currentOccupancy() == 1)
                .verifyComplete();
        verify(repository, never()).save(any());
    }

    @Test
    void full_isRefused() {
        when(repository.reserveSlot(hubId, tenant)).thenReturn(Mono.empty());
        when(repository.findById(hubId, tenant)).thenReturn(Mono.just(hub(1, 1, HubStatus.FULL)));
        StepVerifier.create(service.reserveSlot(hubId, tenant)).expectError(RelayHubStateException.class).verify();
    }

    @Test
    void unknown_isNotFound() {
        when(repository.reserveSlot(hubId, tenant)).thenReturn(Mono.empty());
        when(repository.findById(hubId, tenant)).thenReturn(Mono.empty());
        StepVerifier.create(service.reserveSlot(hubId, tenant)).expectError(GeoNotFoundException.class).verify();
    }

    @Test
    void releaseOnEmptyHub_returnsItUnchanged() {
        when(repository.releaseSlot(hubId, tenant)).thenReturn(Mono.empty());
        when(repository.findById(hubId, tenant)).thenReturn(Mono.just(hub(0, 2, HubStatus.ACTIVE)));
        StepVerifier.create(service.releaseSlot(hubId, tenant)).expectNextMatches(h -> h.currentOccupancy() == 0)
                .verifyComplete();
    }
}
