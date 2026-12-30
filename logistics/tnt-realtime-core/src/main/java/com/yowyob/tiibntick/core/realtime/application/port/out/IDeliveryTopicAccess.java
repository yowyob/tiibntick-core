package com.yowyob.tiibntick.core.realtime.application.port.out;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import reactor.core.publisher.Mono;

/**
 * Outbound port: may the caller follow a delivery (its mission topic, its reroute alerts)? The product layer that
 * knows who the parties of a delivery are implements it (audit 2026-12-25, F3); without an implementation nobody but
 * an administrator follows a delivery.
 */
public interface IDeliveryTopicAccess {

    /** True for a party of the delivery (client, assigned courier, recipient) and for staff. */
    Mono<Boolean> mayFollow(TntSecurityContext ctx, String deliveryId);
}
