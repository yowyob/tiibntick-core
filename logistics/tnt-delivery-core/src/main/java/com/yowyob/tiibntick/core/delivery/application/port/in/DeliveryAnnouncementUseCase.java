package com.yowyob.tiibntick.core.delivery.application.port.in;

import com.yowyob.tiibntick.core.delivery.application.port.in.command.CreateDeliveryAnnouncementCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.RespondToAnnouncementCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.SelectAnnouncementResponseCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.UpdateDeliveryAnnouncementCommand;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Delivery;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.DeliveryAnnouncement;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Inbound port (primary/driving) for the delivery announcement bounded context.
 *
 * <p>Covers the full TiiBnPick-style lifecycle:
 * publish → collect responses → select winner → trigger delivery creation.
 *
 * @author MANFOUO Braun
 */
public interface DeliveryAnnouncementUseCase {

    /**
     * Creates and publishes a new delivery announcement.
     *
     * @return persisted announcement in PUBLISHED status
     */
    Mono<DeliveryAnnouncement> publishAnnouncement(CreateDeliveryAnnouncementCommand command);

    /**
     * Registers a delivery person's response (bid) to an announcement.
     */
    Mono<DeliveryAnnouncement> respondToAnnouncement(RespondToAnnouncementCommand command);

    /**
     * D-423 — registers the response of a courier that the <b>caller has already chosen and checked</b> (a relay point
     * dispatching one of its own drivers): same effect as {@link #respondToAnnouncement}, without requiring the caller
     * to hold the courier's own {@code announcement:respond} permission. Only for trusted server-side callers.
     */
    default Mono<DeliveryAnnouncement> respondOnBehalfOfCourier(RespondToAnnouncementCommand command) {
        return Mono.error(new UnsupportedOperationException("respondOnBehalfOfCourier"));
    }

    /**
     * Client selects a delivery person's response.
     * Side-effect: creates a {@link Delivery}.
     *
     * @return updated announcement in ASSIGNED status
     */
    Mono<DeliveryAnnouncement> selectResponse(SelectAnnouncementResponseCommand command);

    /**
     * Client cancels their announcement.
     */
    Mono<Void> cancelAnnouncement(UUID tenantId, UUID announcementId, UUID clientId);

    /**
     * Amends the amount/currency (only while the announcement is open to responses), the sender and
     * the generic details of an announcement; only its client may do so.
     */
    Mono<DeliveryAnnouncement> updateAnnouncement(UpdateDeliveryAnnouncementCommand command);

    /**
     * Cancels an announcement of any tenant on behalf of a platform administrator (TNT_ADMIN), whoever its owner
     * is: the announcement is a market object, not an organisation's. Audited; same state rules as a client cancel.
     */
    default Mono<Void> cancelAnnouncementAsPlatformAdmin(UUID announcementId, UUID adminUserId, String reason) {
        return Mono.error(new UnsupportedOperationException("not supported"));
    }
}
