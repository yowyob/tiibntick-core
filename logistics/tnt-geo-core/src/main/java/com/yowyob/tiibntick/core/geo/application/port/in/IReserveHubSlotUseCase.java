package com.yowyob.tiibntick.core.geo.application.port.in;

import com.yowyob.tiibntick.core.geo.domain.model.RelayHub;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Inbound port — atomic reservation and release of one place of a relay hub (D-189).
 *
 * <p>A deposit first <em>reserves</em> its place, then writes the inventory and the delivery transition; if a later
 * step fails, the place is <em>released</em>. Both are single conditional statements, so two concurrent deposits on
 * the last place never exceed the capacity.</p>
 *
 * Author: MANFOUO Braun
 */
public interface IReserveHubSlotUseCase {

    /**
     * Takes one place of the hub.
     *
     * @return the hub after the reservation; errors with
     *         {@link com.yowyob.tiibntick.core.geo.domain.exception.GeoNotFoundException} when the hub is unknown and
     *         {@link com.yowyob.tiibntick.core.geo.domain.exception.RelayHubStateException} when it has no free place
     *         or does not take deposits (not approved, not active)
     */
    Mono<RelayHub> reserveSlot(UUID hubId, UUID tenantId);

    /**
     * Frees one place of the hub (never below 0; a full hub becomes active again).
     *
     * @return the hub after the release, unchanged when it was already empty; errors with
     *         {@link com.yowyob.tiibntick.core.geo.domain.exception.GeoNotFoundException} when the hub is unknown
     */
    Mono<RelayHub> releaseSlot(UUID hubId, UUID tenantId);
}
