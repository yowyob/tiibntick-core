package com.yowyob.tiibntick.core.gofreelancer.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;

import com.yowyob.tiibntick.core.gofreelancer.application.usecase.TopsisRankingUseCase.FreelancerCandidate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** GOFP-021: the ranking itself (not only its plumbing) is pinned by tests. */
@DisplayName("TOPSIS ranking of courier candidates")
class TopsisRankingUseCaseTest {

    private static final double PICKUP_LAT = 4.0511, PICKUP_LON = 9.7679; // Douala

    private final TopsisRankingUseCase topsis = new TopsisRankingUseCase();

    private static FreelancerCandidate courier(double lat, double lon, double rating, String vehicle, double volume, double loyalty) {
        return FreelancerCandidate.builder().freelancerId(UUID.randomUUID()).latitude(lat).longitude(lon).rating(rating)
                .vehicleType(vehicle).availableTrunkVolumeM3(volume).loyaltyScore(loyalty).build();
    }

    @Test
    @DisplayName("weights sum to one")
    void weightsSumToOne() {
        assertThat(TopsisWeightsProbe.sum()).isCloseTo(1.0, org.assertj.core.data.Offset.offset(1e-9));
    }

    @Test
    @DisplayName("a near, well-rated courier ranks before a far, poorly rated one, and the list is sorted best first")
    void betterCandidateRanksFirst() {
        FreelancerCandidate good = courier(4.0520, 9.7685, 4.8, "CAR", 0.6, 0.5);
        FreelancerCandidate bad = courier(4.2500, 9.9500, 2.5, "CAR", 0.6, 0.5);
        FreelancerCandidate middle = courier(4.1200, 9.8200, 3.9, "CAR", 0.6, 0.5);

        List<FreelancerCandidate> ranked = topsis.rankCandidates(List.of(bad, middle, good), PICKUP_LAT, PICKUP_LON).block();

        assertThat(ranked).containsExactly(good, middle, bad);
        assertThat(ranked.get(0).getTopsisScore()).isGreaterThan(ranked.get(1).getTopsisScore());
        assertThat(ranked.get(1).getTopsisScore()).isGreaterThan(ranked.get(2).getTopsisScore());
        assertThat(ranked).allSatisfy(c -> assertThat(c.getTopsisScore()).isBetween(0.0, 1.0));
    }

    @Test
    @DisplayName("distance weighs more than rating: a loyal, top-rated courier far away does not overtake a near one")
    void distanceDominates() {
        FreelancerCandidate near = courier(4.0515, 9.7681, 3.5, "CAR", 0.5, 0.0);
        FreelancerCandidate far = courier(4.4000, 10.1000, 5.0, "CAR", 0.5, 1.0);

        List<FreelancerCandidate> ranked = topsis.rankCandidates(List.of(far, near), PICKUP_LAT, PICKUP_LON).block();

        assertThat(ranked.get(0)).isSameAs(near);
    }

    @Test
    @DisplayName("a required vehicle category removes the others; nobody left gives an empty list")
    void vehicleFilter() {
        FreelancerCandidate van = courier(4.0520, 9.7685, 4.0, "VAN", 1.5, 0.2);
        FreelancerCandidate moto = courier(4.0512, 9.7680, 5.0, "MOTORBIKE", 0.1, 0.9);

        List<FreelancerCandidate> trucks = topsis.rankCandidates(List.of(van, moto), PICKUP_LAT, PICKUP_LON, "TRUCK").block();
        assertThat(trucks).containsExactly(van); // a VAN serves a TRUCK request

        assertThat(topsis.rankCandidates(List.of(moto), PICKUP_LAT, PICKUP_LON, "TRUCK").block()).isEmpty();
    }

    @Test
    @DisplayName("an empty list, a single candidate and missing figures are handled")
    void edgeCases() {
        assertThat(topsis.rankCandidates(List.of(), PICKUP_LAT, PICKUP_LON).block()).isEmpty();
        assertThat(topsis.rankCandidates(null, PICKUP_LAT, PICKUP_LON).block()).isEmpty();

        FreelancerCandidate alone = courier(4.06, 9.77, 4.0, "CAR", 0.5, 0.1);
        assertThat(topsis.rankCandidates(List.of(alone), PICKUP_LAT, PICKUP_LON).block().get(0).getTopsisScore()).isEqualTo(1.0);

        FreelancerCandidate blank = FreelancerCandidate.builder().freelancerId(UUID.randomUUID()).latitude(4.07).longitude(9.78).build();
        List<FreelancerCandidate> ranked = topsis.rankCandidates(List.of(blank, alone), PICKUP_LAT, PICKUP_LON).block();
        assertThat(ranked).hasSize(2);
        assertThat(ranked.get(0)).isSameAs(alone);
    }
}
