package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.geo.domain.model.RelayHub;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.NearbyRelayPointView;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.entity.AddressEntity;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.AddressReactiveRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IRelayHubPort;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.relaypoint.RelayPointStatus;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * D-402 — the public search of relay points near a position: nearest first, within the radius, full ones left out,
 * and the hub (occupancy) read only for the nearest ones instead of for every relay point.
 */
class RelayPointNearbySearchTest {

    private final AddressReactiveRepository addresses = mock(AddressReactiveRepository.class);
    private final IRelayHubPort hubs = mock(IRelayHubPort.class);
    private final RelayPointDirectoryService directory = new RelayPointDirectoryService(addresses, null, null, null, hubs);

    private GofpRelayPoint relay(String name, double lat, double lon) {
        UUID address = UUID.randomUUID();
        when(addresses.findById(address)).thenReturn(Mono.just(
                AddressEntity.builder().id(address).street("Rue " + name).city("Yaoundé").latitude(lat).longitude(lon).build()));
        return GofpRelayPoint.builder().id(UUID.randomUUID()).coreRelayPointId(UUID.randomUUID()).name(name)
                .status(RelayPointStatus.APPROVED).isActive(true).physicalAccessAddressId(address).build();
    }

    private void hubWithRoom(GofpRelayPoint rp, int free) {
        hubWithRoomInTenant(rp, free, TenantContextHolder.PLATFORM_TENANT);
    }

    /** Like the real hub repository: a given tenant must be the hub's own, none (null) finds it in any tenant. */
    private void hubWithRoomInTenant(GofpRelayPoint rp, int free, UUID hubTenant) {
        RelayHub hub = mock(RelayHub.class);
        when(hub.isAvailable()).thenReturn(true);
        when(hub.availableSlots()).thenReturn(free);
        when(hub.currentOccupancy()).thenReturn(3);
        when(hubs.findHub(org.mockito.ArgumentMatchers.eq(rp.getCoreRelayPointId()), any())).thenAnswer(i -> {
            UUID asked = i.getArgument(1);
            return asked == null || asked.equals(hubTenant) ? Mono.just(hub)
                    : Mono.error(new com.yowyob.tiibntick.core.geo.domain.exception.GeoNotFoundException(
                            "RelayHub", rp.getCoreRelayPointId().toString()));
        });
    }

    @Test
    void aRelayPointWhoseHubLivesInAnotherTenantIsStillFound() {
        // the hub was provisioned under the tenant of whoever approved it, not the platform's: the search used to ask for
        // the platform tenant only, swallowed the "not found" and answered an empty list for an approved, free relay point
        GofpRelayPoint abc = relay("ABC-STORE", 3.8700, 11.5200);
        hubWithRoomInTenant(abc, 300, UUID.randomUUID());

        StepVerifier.create(directory.nearby(Flux.just(abc), 3.8667, 11.5167, 10, 20).map(n -> n.relayPoint()))
                .assertNext(v -> {
                    assertThat(v.name()).isEqualTo("ABC-STORE");
                    assertThat(v.freePlaces()).isEqualTo(300L);
                })
                .verifyComplete();
    }

    @Test
    void theOccupancyOfAHubInAnotherTenantIsReadToo() {
        GofpRelayPoint abc = relay("ABC-STORE", 3.8700, 11.5200);
        hubWithRoomInTenant(abc, 300, UUID.randomUUID());
        StepVerifier.create(directory.withOccupancy(abc)).assertNext(rp -> assertThat(rp.getFreePlaces()).isEqualTo(300L)).verifyComplete();
    }

    @Test
    void theNearestComeFirstAndTheOnesOutOfRangeOrWithoutCoordinatesAreLeftOut() {
        GofpRelayPoint far = relay("Loin", 4.05, 9.70);          // Douala, ~200 km away
        GofpRelayPoint near = relay("Proche", 3.8700, 11.5200);
        GofpRelayPoint nearer = relay("Tout près", 3.8670, 11.5170);
        GofpRelayPoint unplaced = GofpRelayPoint.builder().id(UUID.randomUUID()).name("Sans adresse").build();
        for (GofpRelayPoint r : List.of(near, nearer)) hubWithRoom(r, 5);

        StepVerifier.create(directory.nearby(Flux.just(far, near, unplaced, nearer), 3.8667, 11.5167, 10, 20)
                        .map(n -> n.relayPoint().name()))
                .expectNext("Tout près", "Proche")
                .verifyComplete();
    }

    @Test
    void aFullRelayPointIsLeftOutAndTheDistanceIsStraightLineInKilometres() {
        GofpRelayPoint full = relay("Plein", 3.8668, 11.5168);
        GofpRelayPoint open = relay("Ouvert", 3.8700, 11.5200);
        hubWithRoom(full, 0);
        hubWithRoom(open, 2);

        List<NearbyRelayPointView> out = new ArrayList<>();
        directory.nearby(Flux.just(full, open), 3.8667, 11.5167, 10, 20).collectList().block().forEach(out::add);
        assertThat(out).hasSize(1);
        assertThat(out.get(0).relayPoint().name()).isEqualTo("Ouvert");
        assertThat(out.get(0).distanceKind()).isEqualTo("STRAIGHT");
        assertThat(out.get(0).distanceKm()).isBetween(0.3, 0.8);
        assertThat(out.get(0).relayPoint().freePlaces()).isEqualTo(2L);
    }

    @Test
    void theHubIsReadOnlyForTheNearestUntilTheLimitIsReached() {
        List<GofpRelayPoint> all = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            GofpRelayPoint r = relay("R" + i, 3.8667 + i * 0.001, 11.5167);
            hubWithRoom(r, 4);
            all.add(r);
        }
        StepVerifier.create(directory.nearby(Flux.fromIterable(all), 3.8667, 11.5167, 50, 3)
                        .map(n -> n.relayPoint().name()))
                .expectNext("R0", "R1", "R2")
                .verifyComplete();
        verify(hubs, times(3)).findHub(any(), any());
    }

    @Test
    void anImpossiblePositionIsABadRequest() {
        StepVerifier.create(directory.nearby(Flux.empty(), 123, 11.5, 10, 20))
                .expectErrorSatisfies(e -> assertThat(e).isInstanceOf(ResponseStatusException.class)
                        .hasMessageContaining("400"))
                .verify();
    }

    @Test
    void d403_theNearbyAndPublicViewsCarryThePicturesOfEachRelayPointReadInOneGo() {
        GofpRelayPoint withPhotos = relay("Avec photos", 3.8700, 11.5200);
        GofpRelayPoint without = relay("Sans photo", 3.8710, 11.5210);
        hubWithRoom(withPhotos, 3);
        hubWithRoom(without, 3);
        RelayPointPhotoService photos = mock(RelayPointPhotoService.class);
        when(photos.photosOf(any())).thenReturn(Mono.just(java.util.Map.of(
                withPhotos.getCoreRelayPointId(), List.of("uploads/images/devanture_1.jpg", "uploads/images/point_2.jpg"))));
        directory.setPhotos(photos);

        List<NearbyRelayPointView> out = directory.nearby(Flux.just(withPhotos, without), 3.8667, 11.5167, 10, 20)
                .collectList().block();
        assertThat(out).hasSize(2);
        assertThat(out.get(0).relayPoint().photoUrls())
                .containsExactly("uploads/images/devanture_1.jpg", "uploads/images/point_2.jpg");
        assertThat(out.get(1).relayPoint().photoUrls()).isEmpty();
        verify(photos, times(1)).photosOf(any());

        StepVerifier.create(directory.publicViews(Flux.just(withPhotos, without)).map(v -> v.photoUrls().size()))
                .expectNext(2, 0).verifyComplete();
        verify(photos, times(2)).photosOf(any());
    }
}
