package com.yowyob.tiibntick.core.agency.onboarding.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OnboardingApplicationTest {

    private static OnboardingApplication fresh() {
        return OnboardingApplication.submit(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "Agence SARL", "Awa Mbarga", "awa@example.org", "+237600000000", "NID-1", "CNI", "k1", "k2", "k3", Instant.now());
    }

    @Test
    void anApplicationStartsSubmittedAndWithoutAKernelIdentity() {
        OnboardingApplication app = fresh();
        assertThat(app.getApplicationStatus()).isEqualTo(OnboardingApplication.ApplicationStatus.SUBMITTED);
        assertThat(app.isKernelIdentityReady()).isFalse();
        assertThat(app.getReviewedBy()).isNull();
    }

    @Test
    void approvingRecordsTheReviewerAndTheDate() {
        OnboardingApplication app = fresh();
        UUID reviewer = UUID.randomUUID();
        Instant at = Instant.now();
        app.approve(reviewer, at);
        assertThat(app.getApplicationStatus()).isEqualTo(OnboardingApplication.ApplicationStatus.APPROVED);
        assertThat(app.getReviewedBy()).isEqualTo(reviewer);
        assertThat(app.getReviewedAt()).isEqualTo(at);
    }

    @Test
    void rejectingKeepsTheReason() {
        OnboardingApplication app = fresh();
        app.reject("Pièce illisible", UUID.randomUUID(), Instant.now());
        assertThat(app.getApplicationStatus()).isEqualTo(OnboardingApplication.ApplicationStatus.REJECTED);
        assertThat(app.getRejectionReason()).isEqualTo("Pièce illisible");
    }

    @Test
    void linkingTheKernelBusinessActorMakesTheIdentityReadyAndNeedsAnId() {
        OnboardingApplication app = fresh();
        UUID actor = UUID.randomUUID();
        app.linkKernelBusinessActor(actor, Instant.now());
        assertThat(app.isKernelIdentityReady()).isTrue();
        assertThat(app.getKernelBusinessActorId()).isEqualTo(actor);
        assertThatThrownBy(() -> fresh().linkKernelBusinessActor(null, Instant.now())).isInstanceOf(IllegalArgumentException.class);
    }
}
