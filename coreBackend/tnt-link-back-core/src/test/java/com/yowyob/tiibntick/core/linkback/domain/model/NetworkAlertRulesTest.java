package com.yowyob.tiibntick.core.linkback.domain.model;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.domain.exception.LinkAccessDeniedException;
import com.yowyob.tiibntick.core.linkback.domain.exception.NetworkAlertDomainException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Community alerts: lifetime, confirmation, closing, moderation")
class NetworkAlertRulesTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID REPORTER = UUID.randomUUID();

    private static NetworkAlert alert(AlertType type) {
        return NetworkAlert.report(TENANT, REPORTER, type, "d", GeoPoint.of(3.8, 11.5), AlertSeverity.MEDIUM);
    }

    @Test
    @DisplayName("every report gets a lifetime that fits what it is: hours for a jam, weeks for a pothole")
    void lifetimeDependsOnType() {
        Instant now = Instant.now();
        assertThat(Duration.between(now, alert(AlertType.TRAFFIC_JAM).getExpiresAt())).isBetween(Duration.ofMinutes(119), Duration.ofMinutes(121));
        assertThat(Duration.between(now, alert(AlertType.POTHOLE).getExpiresAt())).isBetween(Duration.ofDays(29), Duration.ofDays(31));
        for (AlertType type : AlertType.values()) {
            assertThat(alert(type).getExpiresAt()).isAfter(now);
        }
    }

    @Test
    @DisplayName("an alert past its lifetime is expired, and can no longer be confirmed")
    void expiredAlertsCannotBeConfirmed() {
        NetworkAlert a = alert(AlertType.TRAFFIC_JAM);
        Instant later = Instant.now().plus(Duration.ofHours(3));
        assertThat(a.isExpiredAt(Instant.now())).isFalse();
        assertThat(a.isExpiredAt(later)).isTrue();
        assertThatThrownBy(() -> a.confirmBy(UUID.randomUUID(), later)).isInstanceOf(NetworkAlertDomainException.class);
        a.expire();
        assertThat(a.getStatus()).isEqualTo(AlertStatus.EXPIRED);
    }

    @Test
    @DisplayName("the reporter cannot confirm their own report (no trust farming)")
    void reporterCannotConfirmOwnReport() {
        NetworkAlert a = alert(AlertType.POTHOLE);
        assertThatThrownBy(() -> a.confirmBy(REPORTER, Instant.now())).isInstanceOf(NetworkAlertDomainException.class);
        assertThat(a.getConfirmCount()).isZero();
        a.confirmBy(UUID.randomUUID(), Instant.now());
        assertThat(a.getConfirmCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("only the reporter closes an alert")
    void onlyReporterResolves() {
        NetworkAlert a = alert(AlertType.POTHOLE);
        assertThatThrownBy(() -> a.resolveBy(UUID.randomUUID())).isInstanceOf(LinkAccessDeniedException.class);
        assertThatThrownBy(() -> a.resolveBy(null)).isInstanceOf(LinkAccessDeniedException.class);
        a.resolveBy(REPORTER);
        assertThat(a.getStatus()).isEqualTo(AlertStatus.RESOLVED);
    }

    @Test
    @DisplayName("an administrator archives with a reason, which is recorded; without a reason nothing happens")
    void archiveNeedsAReasonAndIsRecorded() {
        NetworkAlert a = alert(AlertType.OTHER);
        UUID admin = UUID.randomUUID();
        assertThatThrownBy(() -> a.archive(admin, " ")).isInstanceOf(NetworkAlertDomainException.class);
        assertThat(a.getStatus()).isEqualTo(AlertStatus.ACTIVE);
        a.archive(admin, " spam ");
        assertThat(a.getStatus()).isEqualTo(AlertStatus.ARCHIVED);
        assertThat(a.getModerationReason()).isEqualTo("spam");
        assertThat(a.getModeratedBy()).isEqualTo(admin);
    }
}
