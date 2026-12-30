package com.yowyob.tiibntick.core.delivery.application.port.out;

import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Outbound port: the check of the hand-over code that certifies a pickup or a delivery (audit 2026-12-25, F4).
 *
 * <p>The lifecycle of a delivery is decided here, but the codes belong to the product layer that issued them (the
 * sender's pickup code, the recipient's delivery code). The routes of this module that certify a hand-over
 * ({@code /pickup}, {@code /complete}) ask this port first: <b>completing without the right code is refused</b>, whoever
 * calls — the escrow is released on {@code DELIVERED}. A delivery that carries no code (created by another layer, for
 * instance an agency dispatch) is let through; platform staff may override with a journaled reason.
 *
 * <p>The module's own internal callers (the product layer that has just verified the code itself) do not go through
 * the HTTP routes, so a code is never counted twice. Optional: when no implementation exists, nothing is checked.
 */
public interface HandoverCodeGate {

    enum Step { PICKUP, DELIVERY }

    /** Completes when the hand-over may be certified; errors (403 / 400) when the code is missing or wrong. */
    Mono<Void> require(UUID tenantId, UUID deliveryId, Step step, String code);
}
