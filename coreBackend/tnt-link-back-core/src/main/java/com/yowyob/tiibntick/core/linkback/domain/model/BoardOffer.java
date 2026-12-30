package com.yowyob.tiibntick.core.linkback.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** One person's offer on an auction listing; making another replaces the first. */
public record BoardOffer(UUID id, UUID listingId, UUID tenantId, UUID offererId, BigDecimal amount, String note,
                         Instant createdAt) {
}
