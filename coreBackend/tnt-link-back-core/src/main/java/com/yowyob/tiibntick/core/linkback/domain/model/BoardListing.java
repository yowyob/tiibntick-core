package com.yowyob.tiibntick.core.linkback.domain.model;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.domain.exception.BoardListingException;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * An entry of the Link board: transport or storage, with a price, an allocation mode, a lifetime after which it
 * disappears by itself, and the radius around its centre inside which people see it.
 */
@Getter
@Builder(toBuilder = true)
public class BoardListing {

    public static final Duration MIN_LIFETIME = Duration.ofMinutes(15);
    public static final Duration MAX_LIFETIME = Duration.ofDays(30);
    public static final double MIN_RADIUS_KM = 0.5;
    public static final double MAX_RADIUS_KM = 200.0;
    public static final Duration DEFAULT_TRANSPORT_LIFETIME = Duration.ofHours(24);
    public static final Duration DEFAULT_STORAGE_LIFETIME = Duration.ofDays(7);
    public static final double DEFAULT_RADIUS_KM = 10.0;

    private final UUID id;
    private final UUID tenantId;
    private final UUID ownerId;
    private final BoardListingKind kind;
    /** The delivery announcement behind a TRANSPORT entry; null for STORAGE. */
    private final UUID announcementId;
    private final String title;
    private final String description;
    private final BigDecimal priceAmount;
    private final String currency;
    private final BoardAllocation allocation;
    private final GeoPoint center;
    private final double radiusKm;
    private final Integer storageDays;
    private final Instant expiresAt;
    private BoardListingStatus status;
    private UUID takerId;
    private final Instant createdAt;
    private Instant updatedAt;

    public static BoardListing publish(UUID tenantId, UUID ownerId, BoardListingKind kind, UUID announcementId,
                                       String title, String description, BigDecimal price, String currency,
                                       BoardAllocation allocation, GeoPoint center, Double radiusKm, Duration lifetime,
                                       Integer storageDays, Instant now) {
        if (title == null || title.isBlank()) {
            throw new BoardListingException("A board entry needs a title");
        }
        if (price == null || price.signum() <= 0) {
            throw new BoardListingException("A board entry needs a price above 0");
        }
        if (currency == null || currency.isBlank()) {
            throw new BoardListingException("A board entry needs a currency");
        }
        if (center == null) {
            throw new BoardListingException("A board entry needs a place");
        }
        if (kind == BoardListingKind.TRANSPORT && announcementId == null) {
            throw new BoardListingException("A transport entry is a delivery announcement");
        }
        if (kind == BoardListingKind.STORAGE && (storageDays == null || storageDays < 1 || storageDays > 365)) {
            throw new BoardListingException("A storage entry needs a duration of 1 to 365 days");
        }
        double radius = radiusKm == null ? DEFAULT_RADIUS_KM : radiusKm;
        if (radius < MIN_RADIUS_KM || radius > MAX_RADIUS_KM) {
            throw new BoardListingException("The visibility radius is " + MIN_RADIUS_KM + " to " + MAX_RADIUS_KM + " km");
        }
        Duration life = lifetime != null ? lifetime
                : kind == BoardListingKind.TRANSPORT ? DEFAULT_TRANSPORT_LIFETIME : DEFAULT_STORAGE_LIFETIME;
        if (life.compareTo(MIN_LIFETIME) < 0 || life.compareTo(MAX_LIFETIME) > 0) {
            throw new BoardListingException("An entry lives from 15 minutes to 30 days");
        }
        return BoardListing.builder()
                .id(UUID.randomUUID()).tenantId(tenantId).ownerId(ownerId).kind(kind).announcementId(announcementId)
                .title(title.trim()).description(description).priceAmount(price).currency(currency)
                .allocation(allocation == null ? BoardAllocation.AUCTION : allocation)
                .center(center).radiusKm(radius)
                .storageDays(kind == BoardListingKind.STORAGE ? storageDays : null)
                .expiresAt(now.plus(life)).status(BoardListingStatus.OPEN).createdAt(now).updatedAt(now).build();
    }

    public boolean isOpenAt(Instant now) {
        return status == BoardListingStatus.OPEN && now.isBefore(expiresAt);
    }

    public boolean isOwnedBy(UUID actorId) {
        return ownerId.equals(actorId);
    }

    /** Whether somebody standing at {@code point} is inside the visibility radius. */
    public boolean isVisibleFrom(GeoPoint point) {
        return point != null && center.haversineDistanceTo(point) <= radiusKm;
    }

    /** What anybody wanting to take or offer on this entry must meet: open, not expired, and not their own. */
    public void assertTakableBy(UUID actorId, Instant now) {
        if (isOwnedBy(actorId)) {
            throw new BoardListingException("You cannot answer your own entry");
        }
        assertOpen(now);
    }

    public void assertOpen(Instant now) {
        if (status == BoardListingStatus.EXPIRED || (status == BoardListingStatus.OPEN && !now.isBefore(expiresAt))) {
            throw new BoardListingException("This entry has expired");
        }
        if (status == BoardListingStatus.CANCELLED) {
            throw new BoardListingException("This entry was cancelled");
        }
        if (status == BoardListingStatus.ASSIGNED) {
            throw new BoardListingException("This entry is already taken");
        }
    }

    public void assignTo(UUID takerId, Instant now) {
        assertOpen(now);
        this.status = BoardListingStatus.ASSIGNED;
        this.takerId = takerId;
        this.updatedAt = now;
    }

    public void cancelBy(UUID actorId, Instant now) {
        if (!isOwnedBy(actorId)) {
            throw new com.yowyob.tiibntick.core.linkback.domain.exception.LinkAccessDeniedException(
                    "Only the owner can cancel this entry");
        }
        if (status != BoardListingStatus.OPEN) {
            throw new BoardListingException("Only an open entry can be cancelled");
        }
        this.status = BoardListingStatus.CANCELLED;
        this.updatedAt = now;
    }

    /** Called by the sweep on an open entry whose lifetime is over. */
    public void expire(Instant now) {
        if (status == BoardListingStatus.OPEN && !now.isBefore(expiresAt)) {
            this.status = BoardListingStatus.EXPIRED;
            this.updatedAt = now;
        }
    }
}
