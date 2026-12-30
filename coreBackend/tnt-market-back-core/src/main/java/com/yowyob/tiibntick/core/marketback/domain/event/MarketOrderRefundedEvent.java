package com.yowyob.tiibntick.core.marketback.domain.event;

import com.yowyob.tiibntick.core.marketback.domain.model.MarketOrderId;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Domain event — the price of a MarketOrder went back to the client (D-372): refund accepted by the provider, ruled by
 * the administrator, or the provider cancelled a paid order. {@code decision} says which.
 */
public record MarketOrderRefundedEvent(
        MarketOrderId orderId, UUID clientId, UUID providerId, long amountXaf, String decision,
        LocalDateTime occurredAt) implements MarketDomainEvent {
    @Override
    public String aggregateId() { return orderId.toString(); }
}
