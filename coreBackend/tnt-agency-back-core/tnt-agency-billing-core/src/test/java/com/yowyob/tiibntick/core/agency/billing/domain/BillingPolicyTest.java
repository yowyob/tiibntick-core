package com.yowyob.tiibntick.core.agency.billing.domain;

import com.yowyob.tiibntick.core.agency.billing.domain.vo.PolicyStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** BOOT-012: characterisation of the agency tariff (money module without any test until now). */
class BillingPolicyTest {

    private static BillingPolicy policy(String base, String perKm, String perKg, String min) {
        return BillingPolicy.create(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Standard", null,
                "XAF", new BigDecimal(base), new BigDecimal(perKm), new BigDecimal(perKg), new BigDecimal(min),
                Instant.parse("2026-12-25T10:00:00Z"));
    }

    @Test
    void newPolicyIsADraftWithoutCorePolicy() {
        BillingPolicy p = policy("500", "100", "50", "800");
        assertThat(p.getStatus()).isEqualTo(PolicyStatus.DRAFT);
        assertThat(p.getCorePolicyId()).isNull();
    }

    @Test
    void estimateAddsDistanceAndWeight() {
        // 500 + 100 x 10 + 50 x 4 = 1700
        assertThat(policy("500", "100", "50", "800").estimate(10, 4)).isEqualByComparingTo("1700");
    }

    @Test
    void estimateNeverGoesBelowTheMinimumPrice() {
        // 500 + 100 x 1 + 0 = 600 < 800
        assertThat(policy("500", "100", "50", "800").estimate(1, 0)).isEqualByComparingTo("800");
    }

    @Test
    void estimateAtTheMinimumIsKept() {
        assertThat(policy("500", "100", "50", "800").estimate(3, 0)).isEqualByComparingTo("800");
    }

    @Test
    void archivedPolicyCannotBeReactivated() {
        BillingPolicy p = policy("500", "100", "50", "800");
        p.activate(Instant.now());
        assertThat(p.getStatus()).isEqualTo(PolicyStatus.ACTIVE);
        p.archive(Instant.now());
        assertThatThrownBy(() -> p.activate(Instant.now())).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void corePolicyLinkIsKept() {
        BillingPolicy p = policy("500", "100", "50", "800");
        UUID core = UUID.randomUUID();
        p.linkCorePolicy(core, Instant.now());
        assertThat(p.getCorePolicyId()).isEqualTo(core);
    }
}
