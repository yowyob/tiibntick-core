package com.yowyob.tiibntick.core.gofreelancer.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.auth.application.port.out.IDeliveryOpsRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.model.DeliveryOpsRules;
import com.yowyob.tiibntick.core.gofreelancer.application.usecase.TopsisRankingUseCase.FreelancerCandidate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/** D-374: at most N couriers are notified of an offer (10 by default, adjustable), best ranked first. */
class MatchingNotificationCapTest {

    private static List<FreelancerCandidate> candidates(int n) {
        List<FreelancerCandidate> all = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            // shuffled order on purpose: scores are not sorted in the input
            all.add(FreelancerCandidate.builder().freelancerId(UUID.randomUUID())
                    .topsisScore((double) ((i * 7) % n) / n).build());
        }
        all.add(FreelancerCandidate.builder().freelancerId(UUID.randomUUID()).topsisScore(null).build());
        return all;
    }

    @Test
    void keepsTheBestRankedFirstAndNoMoreThanTheCap() {
        List<FreelancerCandidate> ranked = candidates(25);
        List<FreelancerCandidate> best = MatchingUseCase.bestRanked(ranked, 10);
        assertThat(best).hasSize(10);
        assertThat(best).extracting(FreelancerCandidate::getTopsisScore)
                .isSortedAccordingTo(java.util.Comparator.reverseOrder());
        double worstKept = best.get(9).getTopsisScore();
        long strictlyBetterLeftOut = ranked.stream().filter(c -> !best.contains(c))
                .filter(c -> c.getTopsisScore() != null && c.getTopsisScore() > worstKept).count();
        assertThat(strictlyBetterLeftOut).isZero();
    }

    @Test
    void aShortListIsKeptWhole() {
        assertThat(MatchingUseCase.bestRanked(candidates(3), 10)).hasSize(4);
    }

    @Test
    void theCapIsAtLeastOne() {
        assertThat(MatchingUseCase.bestRanked(candidates(5), 0)).hasSize(1);
    }

    @Test
    void defaultsToTenWithoutRulesAndFollowsTheAdministrator() {
        MatchingUseCase useCase = mock(MatchingUseCase.class, org.mockito.Mockito.CALLS_REAL_METHODS);
        StepVerifier.create(useCase.maxNotified(UUID.randomUUID())).expectNext(10).verifyComplete();

        IDeliveryOpsRulesPolicy policy = mock(IDeliveryOpsRulesPolicy.class);
        UUID tenant = UUID.randomUUID();
        when(policy.deliveryOpsRulesOf(tenant)).thenReturn(Mono.just(
                new DeliveryOpsRules(false, 4, new BigDecimal("50000"), new BigDecimal("100000"), "XAF")));
        useCase.setOpsRules(policy);
        StepVerifier.create(useCase.maxNotified(tenant)).expectNext(4).verifyComplete();

        UUID broken = UUID.randomUUID();
        when(policy.deliveryOpsRulesOf(broken)).thenReturn(Mono.error(new IllegalStateException("db")));
        StepVerifier.create(useCase.maxNotified(broken)).expectNext(10).verifyComplete();
    }
}
