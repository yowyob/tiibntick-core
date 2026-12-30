package com.yowyob.tiibntick.core.linkback.adapter.in.web.response;

import com.yowyob.tiibntick.core.linkback.domain.model.BoardListing;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardOffer;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleViolation;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BoardListingResponse(UUID id, String kind, UUID ownerId, UUID announcementId, String title, String description,
                                   BigDecimal price, String currency, String allocation, double latitude, double longitude,
                                   double radiusKm, Integer storageDays, Instant expiresAt, String status, UUID takerId,
                                   Instant createdAt) {

    public static BoardListingResponse of(BoardListing l) {
        return new BoardListingResponse(l.getId(), l.getKind().name(), l.getOwnerId(), l.getAnnouncementId(), l.getTitle(),
                l.getDescription(), l.getPriceAmount(), l.getCurrency(), l.getAllocation().name(),
                l.getCenter().latitude(), l.getCenter().longitude(), l.getRadiusKm(), l.getStorageDays(), l.getExpiresAt(),
                l.getStatus().name(), l.getTakerId(), l.getCreatedAt());
    }

    /** What publishing gives back: the entry, its announcement when it is a transport, and the rules it breaks. */
    public record Published(BoardListingResponse listing, BoardEntryResponse announcement,
                            List<DaoRuleResponses.Violation> warnings) {
        public static Published of(BoardListing listing,
                                   com.yowyob.tiibntick.core.delivery.domain.model.aggregate.DeliveryAnnouncement announcement,
                                   List<DaoRuleViolation> warnings) {
            return new Published(BoardListingResponse.of(listing),
                    announcement == null ? null : BoardEntryResponseMapper.toResponse(announcement),
                    warnings.stream().map(DaoRuleResponses.Violation::of).toList());
        }
    }

    public record Offer(UUID id, UUID offererId, BigDecimal amount, String note, Instant createdAt) {
        public static Offer of(BoardOffer o) {
            return new Offer(o.id(), o.offererId(), o.amount(), o.note(), o.createdAt());
        }
    }
}
