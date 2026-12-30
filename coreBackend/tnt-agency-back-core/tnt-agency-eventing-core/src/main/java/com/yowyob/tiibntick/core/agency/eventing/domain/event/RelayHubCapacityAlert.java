package com.yowyob.tiibntick.core.agency.eventing.domain.event;

import com.yowyob.tiibntick.common.domain.event.TntDomainEvent;

import java.time.Instant;
import java.util.UUID;

/**
 * Integration event (D-379): the occupancy of an agency relay hub crossed the alert threshold (90 % of its capacity),
 * or the hub is full. Published once when the threshold is crossed, so the operator can act before refusing deposits.
 * Routed to {@code tnt.agency.events}.
 */
public record RelayHubCapacityAlert(
        UUID eventId,
        UUID aggregateId,
        UUID tenantId,
        UUID hubId,
        int occupancy,
        int capacity,
        boolean full,
        Instant occurredAt
) implements TntDomainEvent {

    @Override public String getEventType()     { return "RelayHubCapacityAlert"; }
    @Override public UUID getEventId()         { return eventId; }
    @Override public UUID getAggregateId()     { return aggregateId; }
    @Override public String getAggregateType() { return "AgencyRelayHub"; }
    @Override public UUID getTenantId()        { return tenantId; }
    @Override public Instant getOccurredAt()   { return occurredAt; }
    @Override public String getCorrelationId() { return eventId.toString(); }
    @Override public long getSequenceNumber()  { return 1L; }
}
