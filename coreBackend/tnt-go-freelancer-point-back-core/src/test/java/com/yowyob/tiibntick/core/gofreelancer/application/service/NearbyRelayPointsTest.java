package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.entity.AddressEntity;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.AddressReactiveRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.relaypoint.RelayPointStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** D-226 — relay points near a position, nearest first. */
@DisplayName("Relay points near a position")
class NearbyRelayPointsTest {

    private final Map<UUID, AddressEntity> rows = new HashMap<>();
    private final AddressReactiveRepository addresses = mock(AddressReactiveRepository.class);
    private final RelayPointDirectoryService directory =
            new RelayPointDirectoryService(addresses, null, null, null, null);

    NearbyRelayPointsTest() {
        when(addresses.findById(any(UUID.class))).thenAnswer(i -> {
            AddressEntity a = rows.get(i.<UUID>getArgument(0));
            return a == null ? Mono.empty() : Mono.just(a);
        });
    }

    private GofpRelayPoint relay(String name, Double lat, Double lon) {
        UUID address = UUID.randomUUID();
        if (lat != null) rows.put(address, AddressEntity.builder().id(address).city("Yaoundé").latitude(lat).longitude(lon).build());
        return GofpRelayPoint.builder().id(UUID.randomUUID()).name(name).status(RelayPointStatus.APPROVED)
                .isActive(true).physicalAccessAddressId(address).build();
    }

    @Test
    @DisplayName("nearest first, with the straight-line distance; the far one and the unplaced one are left out")
    void nearestFirst() {
        Flux<GofpRelayPoint> all = Flux.just(
                relay("Mvan", 3.8226, 11.5163),
                relay("Bastos", 3.8940, 11.5109),
                relay("Douala", 4.0511, 9.7679),
                relay("Sans position", null, null));
        StepVerifier.create(directory.nearby(all, 3.8960, 11.5100, 20, 20).map(n -> n.relayPoint().name()))
                .expectNext("Bastos", "Mvan").verifyComplete();
        StepVerifier.create(directory.nearby(all, 3.8960, 11.5100, 20, 20))
                .assertNext(n -> {
                    assertThat(n.distanceKm()).isLessThan(0.5);
                    assertThat(n.distanceKind()).isEqualTo("STRAIGHT");
                })
                .assertNext(n -> assertThat(n.distanceKm()).isBetween(7.0, 9.0))
                .verifyComplete();
    }

    @Test
    @DisplayName("the limit and the radius are bounded")
    void bounded() {
        Flux<GofpRelayPoint> all = Flux.just(relay("A", 3.89, 11.51), relay("B", 3.88, 11.51), relay("C", 3.87, 11.51));
        StepVerifier.create(directory.nearby(all, 3.89, 11.51, 20, 2)).expectNextCount(2).verifyComplete();
        // a huge radius is capped at 200 km: Douala (about 200 km as the crow flies) is not guaranteed, Yaoundé ones are
        StepVerifier.create(directory.nearby(all, 3.89, 11.51, 1e9, 0)).expectNextCount(3).verifyComplete();
    }

    @Test
    @DisplayName("an impossible position is a 400, not a 500")
    void badPosition() {
        StepVerifier.create(directory.nearby(Flux.empty(), 123.0, 11.0, 10, 10))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode())
                        .isEqualTo(HttpStatus.BAD_REQUEST)).verify();
    }
}
