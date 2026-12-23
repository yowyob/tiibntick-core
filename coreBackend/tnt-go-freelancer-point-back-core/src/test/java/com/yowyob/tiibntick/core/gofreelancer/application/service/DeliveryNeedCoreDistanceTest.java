package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.common.vo.Address;
import com.yowyob.tiibntick.common.vo.GeoCoordinates;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AddressDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.DeliveryNeedRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.AddressUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.AdminRelayPointUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.FreelancerEligibilityUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.FreelancerPriceQuoteUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IMapsPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.PushNotificationPort;
import com.yowyob.tiibntick.core.gofreelancer.application.usecase.MatchingUseCase;
import com.yowyob.tiibntick.core.gofreelancer.config.GofpMapsProperties;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.GeocodeMatch;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.LatLon;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.MapTile;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.PlaceSuggestion;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.ReverseGeocode;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.RouteEstimate;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** D-226 — a delivery need is stored with the distance the Core computed, whatever the browser sent. */
@DisplayName("Need creation: the Core decides the distance")
class DeliveryNeedCoreDistanceTest {

    private static final UUID OWNER = UUID.randomUUID();

    private static AddressDTO address(double lat, double lon) {
        return AddressDTO.builder().id(UUID.randomUUID()).address(Address.builder().street("x").city("Yaoundé")
                .country("CM").coordinates(GeoCoordinates.of(lat, lon)).build()).build();
    }

    private static IMapsPort maas(Mono<RouteEstimate> answer) {
        return new IMapsPort() {
            public Flux<PlaceSuggestion> autocomplete(String p, Double a, Double b) { return Flux.empty(); }
            public Flux<PlaceSuggestion> search(String q, Double a, Double b, String c, Double r) { return Flux.empty(); }
            public Flux<PlaceSuggestion> nearby(double a, double b, double r) { return Flux.empty(); }
            public Flux<GeocodeMatch> geocode(String q) { return Flux.empty(); }
            public Mono<ReverseGeocode> reverse(double a, double b) { return Mono.empty(); }
            public Mono<RouteEstimate> route(java.util.List<LatLon> w, String mode) { return answer; }
            public Mono<String> style(String n) { return Mono.empty(); }
            public Mono<MapTile> tile(String t, int z, int x, int y) { return Mono.empty(); }
        };
    }

    private AtomicReference<DeliveryNeed> create(Mono<RouteEstimate> maasAnswer, Double sentKm, Integer sentMin) {
        IDeliveryNeedRepository repo = mock(IDeliveryNeedRepository.class);
        AddressUseCase addresses = mock(AddressUseCase.class);
        AtomicReference<DeliveryNeed> saved = new AtomicReference<>();
        when(addresses.createAddress(any())).thenReturn(Mono.just(address(3.8940, 11.5109)), Mono.just(address(3.8226, 11.5163)));
        when(addresses.getAddressById(any())).thenReturn(Mono.just(address(3.89, 11.51)));
        when(repo.save(any(DeliveryNeed.class))).thenAnswer(i -> {
            saved.set(i.getArgument(0));
            return Mono.just(i.<DeliveryNeed>getArgument(0));
        });
        DeliveryNeedApplicationService service = new DeliveryNeedApplicationService(repo,
                mock(AdminRelayPointUseCase.class), mock(PushNotificationPort.class), mock(MatchingUseCase.class),
                addresses, mock(GofpUserRepository.class), mock(GofpFreelancerRepository.class),
                mock(FreelancerPriceQuoteUseCase.class), mock(FreelancerEligibilityUseCase.class));
        service.setRouteMetrics(new RouteMetricsService(new MapsService(maas(maasAnswer), new GofpMapsProperties())));

        DeliveryNeedRequestDTO request = new DeliveryNeedRequestDTO();
        request.setUserId(OWNER);
        request.setTitle("Colis");
        request.setPickupAddress(address(3.8940, 11.5109));
        request.setDeliveryAddress(address(3.8226, 11.5163));
        request.setDistance(sentKm);
        request.setDuration(sentMin);
        try {
            service.createDeliveryNeed(request, OWNER).block();
        } catch (RuntimeException e) {
            // the rest of the flow (enrichment) is not what is under test: the need was saved before it
            if (saved.get() == null) throw e;
        }
        return saved;
    }

    @Test
    @DisplayName("a browser that sends 0 km and 1 minute gets the route of the Core")
    void zeroKmBecomesTheRoute() {
        DeliveryNeed need = create(Mono.just(new RouteEstimate(9_420.0, 1_080, new ObjectMapper().createObjectNode())),
                0.0, 1).get();
        assertThat(need.getDistance()).isEqualTo(9.42);
        assertThat(need.getDuration()).isEqualTo(18);
    }

    @Test
    @DisplayName("MAAS unavailable: 0 km is raised to the straight line, never stored as 0")
    void maasDownNeverStoresZero() {
        DeliveryNeed need = create(Mono.error(new IllegalStateException("down")), 0.0, 10).get();
        assertThat(need.getDistance()).isBetween(7.5, 8.5);
        assertThat(need.getDuration()).isEqualTo(10);
    }
}
