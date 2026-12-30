package com.yowyob.tiibntick.core.linkback.domain.model;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.domain.exception.LinkAccessDeniedException;
import com.yowyob.tiibntick.core.linkback.domain.exception.NetworkAlertDomainException;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

/**
 * Aggregate root for a community-reported traffic alert on the Link network
 * (pothole, flooding, road closure...). Genuinely Link-specific — no equivalent
 * exists in tnt-incident-core, which manages incidents blocking an active
 * delivery, not community-reported road hazards.
 *
 * @author Dilane PAFE
 */
@Getter
@Builder
public class NetworkAlert {

    private final UUID id;
    private final UUID tenantId;
    private final UUID reporterId;
    private final AlertType type;
    private final String description;
    private final GeoPoint location;
    private final AlertSeverity severity;
    private AlertStatus status;
    private int confirmCount;
    private final Instant createdAt;
    private Instant updatedAt;
    private Instant resolvedAt;
    private Instant expiresAt;
    private String moderationReason;
    private UUID moderatedBy;

    public static NetworkAlert report(UUID tenantId, UUID reporterId, AlertType type,
                                       String description, GeoPoint location, AlertSeverity severity) {
        if (location == null) {
            throw new NetworkAlertDomainException("A network alert must have a location");
        }
        Instant now = Instant.now();
        return NetworkAlert.builder()
                .id(UUID.randomUUID())
                .tenantId(tenantId)
                .reporterId(reporterId)
                .type(type)
                .description(description)
                .location(location)
                .severity(severity != null ? severity : AlertSeverity.MEDIUM)
                .status(AlertStatus.ACTIVE)
                .confirmCount(0)
                .expiresAt(now.plus((type != null ? type : AlertType.OTHER).defaultLifetime()))
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    /** Whether the alert should no longer be shown, even if nobody closed it. */
    public boolean isExpiredAt(Instant now) {
        return expiresAt != null && !expiresAt.isAfter(now);
    }

    /**
     * A confirmation from somebody other than the reporter. One person confirms an alert once: the
     * caller records that in the confirmation table, this method only refuses what is never allowed.
     */
    public void confirmBy(UUID actorId, Instant now) {
        assertConfirmableBy(actorId, now);
        this.confirmCount++;
        this.updatedAt = now;
    }

    /** Refuses what is never allowed (the reporter, an alert that is over) without changing anything. */
    public void assertConfirmableBy(UUID actorId, Instant now) {
        if (actorId != null && actorId.equals(reporterId)) {
            throw new NetworkAlertDomainException("You cannot confirm your own report");
        }
        if (status != AlertStatus.ACTIVE || isExpiredAt(now)) {
            throw new NetworkAlertDomainException("Cannot confirm a non-active alert: " + id);
        }
    }

    /** The person who reported it says it is over. */
    public void resolveBy(UUID actorId) {
        if (actorId == null || !actorId.equals(reporterId)) {
            throw new LinkAccessDeniedException("Only the person who reported an alert can close it");
        }
        resolve();
    }

    /** The lifetime is over: the alert leaves the map without anyone closing it. */
    public void expire() {
        if (status == AlertStatus.ACTIVE) {
            this.status = AlertStatus.EXPIRED;
            this.updatedAt = Instant.now();
        }
    }

    /** Moderation: an administrator removes the alert and says why. */
    public void archive(UUID administratorId, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new NetworkAlertDomainException("A reason is required to archive an alert");
        }
        this.status = AlertStatus.ARCHIVED;
        this.moderatedBy = administratorId;
        this.moderationReason = reason.trim();
        this.updatedAt = Instant.now();
    }

    public void resolve() {
        if (status == AlertStatus.RESOLVED) {
            throw new NetworkAlertDomainException("Alert already resolved: " + id);
        }
        this.status = AlertStatus.RESOLVED;
        this.resolvedAt = Instant.now();
        this.updatedAt = this.resolvedAt;
    }
}
