package com.yowyob.tiibntick.core.linkback.application.port.out;

import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;

/** Tells a person something in their own language through the notification module. Never fails the caller. */
public interface ILinkNotifier {

    String COURIER_NEAR = "notify.link.courier_near";
    String COURIER_ARRIVING = "notify.link.courier_arriving";
    String POOLING_CONFIRM_DEPOSIT = "notify.link.pooling_confirm_deposit";
    String POOLING_PARCEL_WAITING = "notify.link.pooling_parcel_waiting";
    String CHALLENGE_COMPLETED = "notify.link.challenge_completed";

    Mono<Void> notify(UUID tenantId, UUID recipientId, String templateKey, Map<String, Object> params, boolean actionable);
}
