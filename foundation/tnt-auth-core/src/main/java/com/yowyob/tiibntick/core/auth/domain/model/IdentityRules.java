package com.yowyob.tiibntick.core.auth.domain.model;

import java.time.Instant;

/**
 * The three platform switches that ask for a verified identity (D-262 Q4, Q17, Q18).
 *
 * @param delivery           a verified identity is needed to take deliveries (default off)
 * @param deliveryEffectiveAt when the delivery rule starts, {@code null} meaning at once
 * @param withdrawal         needed to withdraw money (default on)
 * @param relayOps           needed to operate a relay point (default on)
 */
public record IdentityRules(boolean delivery, Instant deliveryEffectiveAt, boolean withdrawal, boolean relayOps) {

    public static IdentityRules defaults() {
        return new IdentityRules(false, null, true, true);
    }

    public boolean deliveryRequiredAt(Instant now) {
        return delivery && (deliveryEffectiveAt == null || !deliveryEffectiveAt.isAfter(now));
    }

    public boolean required(IdentityScope scope, Instant now) {
        return switch (scope) {
            case DELIVERY -> deliveryRequiredAt(now);
            case WITHDRAWAL -> withdrawal;
            case RELAY_OPS -> relayOps;
            // the caller already compared the declared value with the threshold: nothing more to switch
            case DECLARED_VALUE -> true;
        };
    }
}
