package com.yowyob.tiibntick.core.linkback.domain.model;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.domain.exception.BoardListingException;
import com.yowyob.tiibntick.core.linkback.domain.exception.LinkAccessDeniedException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Board entries")
class BoardListingTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID OWNER = UUID.randomUUID();
    private static final GeoPoint PLACE = GeoPoint.of(3.85, 11.50);
    private static final Instant NOW = Instant.parse("2026-12-24T10:00:00Z");

    private static BoardListing storage(Double radius, Duration life, BoardAllocation allocation) {
        return BoardListing.publish(TENANT, OWNER, BoardListingKind.STORAGE, null, "Garage", "dry", new BigDecimal("1500"),
                "XAF", allocation, PLACE, radius, life, 7, NOW);
    }

    @Test
    @DisplayName("defaults: auction, 7 days for storage, 24 h for transport, 10 km")
    void defaults() {
        BoardListing s = storage(null, null, null);
        assertThat(s.getAllocation()).isEqualTo(BoardAllocation.AUCTION);
        assertThat(s.getRadiusKm()).isEqualTo(10.0);
        assertThat(s.getExpiresAt()).isEqualTo(NOW.plus(Duration.ofDays(7)));
        BoardListing t = BoardListing.publish(TENANT, OWNER, BoardListingKind.TRANSPORT, UUID.randomUUID(), "Colis", null,
                BigDecimal.TEN, "XAF", null, PLACE, null, null, null, NOW);
        assertThat(t.getExpiresAt()).isEqualTo(NOW.plus(Duration.ofHours(24)));
        assertThat(t.getStorageDays()).isNull();
        assertThat(t.getStatus()).isEqualTo(BoardListingStatus.OPEN);
    }

    @Test
    @DisplayName("what cannot be published is refused: price, radius, lifetime, storage days, transport without announcement")
    void refusals() {
        assertThatThrownBy(() -> BoardListing.publish(TENANT, OWNER, BoardListingKind.STORAGE, null, " ", null, BigDecimal.TEN, "XAF", null, PLACE, null, null, 3, NOW)).isInstanceOf(BoardListingException.class);
        assertThatThrownBy(() -> BoardListing.publish(TENANT, OWNER, BoardListingKind.STORAGE, null, "x", null, BigDecimal.ZERO, "XAF", null, PLACE, null, null, 3, NOW)).isInstanceOf(BoardListingException.class);
        assertThatThrownBy(() -> storage(0.1, null, null)).isInstanceOf(BoardListingException.class);
        assertThatThrownBy(() -> storage(500.0, null, null)).isInstanceOf(BoardListingException.class);
        assertThatThrownBy(() -> storage(null, Duration.ofMinutes(5), null)).isInstanceOf(BoardListingException.class);
        assertThatThrownBy(() -> storage(null, Duration.ofDays(31), null)).isInstanceOf(BoardListingException.class);
        assertThatThrownBy(() -> BoardListing.publish(TENANT, OWNER, BoardListingKind.STORAGE, null, "x", null, BigDecimal.TEN, "XAF", null, PLACE, null, null, 0, NOW)).isInstanceOf(BoardListingException.class);
        assertThatThrownBy(() -> BoardListing.publish(TENANT, OWNER, BoardListingKind.TRANSPORT, null, "x", null, BigDecimal.TEN, "XAF", null, PLACE, null, null, null, NOW)).isInstanceOf(BoardListingException.class);
    }

    @Test
    @DisplayName("visible only inside its radius")
    void radius() {
        BoardListing l = storage(2.0, null, null);
        assertThat(l.isVisibleFrom(GeoPoint.of(3.855, 11.505))).isTrue();   // about 0.8 km
        assertThat(l.isVisibleFrom(GeoPoint.of(3.95, 11.60))).isFalse();    // about 15 km
        assertThat(l.isVisibleFrom(null)).isFalse();
    }

    @Test
    @DisplayName("nobody answers their own entry, an expired, cancelled or taken one; the clock decides expiry")
    void takability() {
        BoardListing l = storage(null, Duration.ofHours(1), null);
        UUID other = UUID.randomUUID();
        assertThatThrownBy(() -> l.assertTakableBy(OWNER, NOW)).hasMessageContaining("own");
        l.assertTakableBy(other, NOW.plusSeconds(3599));
        assertThatThrownBy(() -> l.assertTakableBy(other, NOW.plusSeconds(3600))).hasMessageContaining("expired");
        assertThat(l.isOpenAt(NOW.plusSeconds(3599))).isTrue();
        assertThat(l.isOpenAt(NOW.plusSeconds(3600))).isFalse();

        l.assignTo(other, NOW.plusSeconds(10));
        assertThat(l.getTakerId()).isEqualTo(other);
        assertThatThrownBy(() -> l.assertTakableBy(UUID.randomUUID(), NOW.plusSeconds(11))).hasMessageContaining("taken");
    }

    @Test
    @DisplayName("only the owner cancels, and only while open; the sweep expires only what is due")
    void cancelAndExpire() {
        BoardListing l = storage(null, Duration.ofHours(1), null);
        assertThatThrownBy(() -> l.cancelBy(UUID.randomUUID(), NOW)).isInstanceOf(LinkAccessDeniedException.class);
        l.expire(NOW.plusSeconds(60));
        assertThat(l.getStatus()).isEqualTo(BoardListingStatus.OPEN);
        l.expire(NOW.plusSeconds(3600));
        assertThat(l.getStatus()).isEqualTo(BoardListingStatus.EXPIRED);
        assertThatThrownBy(() -> l.cancelBy(OWNER, NOW)).isInstanceOf(BoardListingException.class);

        BoardListing m = storage(null, Duration.ofHours(1), null);
        m.cancelBy(OWNER, NOW);
        assertThat(m.getStatus()).isEqualTo(BoardListingStatus.CANCELLED);
        assertThatThrownBy(() -> m.assertOpen(NOW)).hasMessageContaining("cancelled");
    }
}
