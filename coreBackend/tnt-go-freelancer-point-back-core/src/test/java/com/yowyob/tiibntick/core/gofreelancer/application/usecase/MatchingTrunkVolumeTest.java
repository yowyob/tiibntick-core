package com.yowyob.tiibntick.core.gofreelancer.application.usecase;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.FreelancerVehicleRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryAnnouncementPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IEventPublisherPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IFreelancerProviderPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IGeolocationPort;
import com.yowyob.tiibntick.core.gofreelancer.application.service.FreelancerVehicleApplicationService;
import com.yowyob.tiibntick.core.gofreelancer.application.service.NotificationService;
import com.yowyob.tiibntick.core.gofreelancer.application.usecase.TopsisRankingUseCase.FreelancerCandidate;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.FreelancerVehicle;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * D-191 — the volume filter of the matching: an unknown trunk ({@code null}) leaves the courier a candidate (ranked
 * after the couriers whose trunk fits, TOPSIS C3); a known trunk too small is still filtered out.
 */
@DisplayName("D-191 — matching and unknown trunk")
class MatchingTrunkVolumeTest {

    private static final double LAT = 3.8480, LON = 11.5021;
    private final UUID noTrunk = UUID.randomUUID();
    private final UUID smallTrunk = UUID.randomUUID();
    private final UUID bigTrunk = UUID.randomUUID();
    private final Map<UUID, FreelancerVehicle> vehicles = new HashMap<>();
    private MatchingUseCase matching;

    @BeforeEach
    void setUp() {
        // courier registered by the app: only a load in kg, no trunk dimensions
        vehicles.put(noTrunk, FreelancerVehicle.builder().freelancerId(noTrunk).vehicleType("MOTORBIKE").build());
        vehicles.put(smallTrunk, FreelancerVehicle.builder().freelancerId(smallTrunk).vehicleType("MOTORBIKE")
                .trunkLength(10.0).trunkWidth(10.0).trunkHeight(10.0).trunkDimensionUnit("cm").build());   // 0.001 m³
        vehicles.put(bigTrunk, FreelancerVehicle.builder().freelancerId(bigTrunk).vehicleType("MOTORBIKE")
                .trunkLength(100.0).trunkWidth(50.0).trunkHeight(50.0).trunkDimensionUnit("cm").build());  // 0.25 m³

        FreelancerVehicleRepository vehicleRepo = mock(FreelancerVehicleRepository.class);
        when(vehicleRepo.findByFreelancerId(any())).thenAnswer(i -> Mono.justOrEmpty(vehicles.get(i.<UUID>getArgument(0))));
        DeliveryRepository deliveries = mock(DeliveryRepository.class);
        when(deliveries.sumOccupiedVolumeM3ByFreelancerId(any())).thenReturn(Mono.just(0.0));
        GofpFreelancerRepository freelancers = mock(GofpFreelancerRepository.class);
        when(freelancers.findById(any(UUID.class))).thenAnswer(i -> Mono.just(GofpFreelancer.builder()
                .id(i.getArgument(0)).rating(4.0).remainingDeliveries(5).build()));
        IFreelancerProviderPort provider = mock(IFreelancerProviderPort.class);
        when(provider.findActiveCandidatesNear(anyDouble(), anyDouble(), anyDouble())).thenAnswer(i -> Mono.just(
                List.of(candidate(noTrunk), candidate(smallTrunk), candidate(bigTrunk))));
        matching = new MatchingUseCase(new TopsisRankingUseCase(), mock(IDeliveryAnnouncementPort.class),
                mock(IGeolocationPort.class), vehicleRepo, deliveries, new FreelancerVehicleApplicationService(),
                freelancers, provider, mock(IEventPublisherPort.class), mock(NotificationService.class),
                new ObjectMapper());
    }

    private static FreelancerCandidate candidate(UUID id) {
        return FreelancerCandidate.builder().freelancerId(id).latitude(LAT).longitude(LON).build();
    }

    private List<UUID> match(double packetVolumeM3) {
        return matching.processMatchingForDeliveryNeed(UUID.randomUUID(), LAT, LON, LAT + 0.01, LON + 0.01,
                        packetVolumeM3, null).block()
                .stream().map(FreelancerCandidate::getFreelancerId).toList();
    }

    @Test
    @DisplayName("parcel without dimensions (default 10 cm cube): the courier without trunk is proposed, after the big trunk")
    void unknownTrunkStaysCandidate_rankedAfterTheTrunkThatFits() {
        double defaultParcelM3 = 0.1 * 0.1 * 0.1; // ParcelPortAdapter.DEFAULT_DIMENSION_CM, unchanged
        assertThat(match(defaultParcelM3)).containsExactly(bigTrunk, noTrunk);
    }

    @Test
    @DisplayName("a known trunk too small stays out")
    void knownTrunkTooSmallStaysOut() {
        assertThat(match(0.05)).doesNotContain(smallTrunk).contains(noTrunk, bigTrunk);
    }

    @Test
    @DisplayName("TrunkVolumes: missing or ≤ 0 dimension → unknown (null), never 0")
    void unknownIsNullNotZero() {
        FreelancerVehicleApplicationService calc = new FreelancerVehicleApplicationService();
        assertThat(TrunkVolumes.availableM3(vehicles.get(noTrunk), 0.0, calc)).isNull();
        assertThat(TrunkVolumes.availableM3(FreelancerVehicle.builder().trunkLength(1.0).trunkWidth(0.0)
                .trunkHeight(1.0).build(), 0.0, calc)).isNull();
        assertThat(TrunkVolumes.availableM3(null, 0.0, calc)).isNull();
        assertThat(TrunkVolumes.availableM3(vehicles.get(bigTrunk), 0.05, calc)).isEqualTo(0.2, org.assertj.core.data.Offset.offset(1e-9));
        assertThat(TrunkVolumes.availableM3(vehicles.get(smallTrunk), 1.0, calc)).isZero();
        assertThat(TrunkVolumes.fits(null, 5.0)).isTrue();
        assertThat(TrunkVolumes.fits(0.0, 5.0)).isFalse();
        assertThat(TrunkVolumes.fits(0.0, 0.0)).isTrue();
    }

    @Test
    @DisplayName("TOPSIS C3: an unknown trunk counts as 0, so it ranks after a trunk that fits (no change to TOPSIS)")
    void topsisRanksUnknownTrunkAfterAKnownOne() {
        FreelancerCandidate unknown = FreelancerCandidate.builder().freelancerId(noTrunk).latitude(LAT).longitude(LON)
                .rating(4.0).vehicleType("MOTORBIKE").availableTrunkVolumeM3(null).build();
        FreelancerCandidate known = FreelancerCandidate.builder().freelancerId(bigTrunk).latitude(LAT).longitude(LON)
                .rating(4.0).vehicleType("MOTORBIKE").availableTrunkVolumeM3(0.25).build();
        List<FreelancerCandidate> ranked = new TopsisRankingUseCase()
                .rankCandidates(List.of(unknown, known), LAT, LON).block();
        assertThat(ranked).extracting(FreelancerCandidate::getFreelancerId).containsExactly(bigTrunk, noTrunk);
    }
}
