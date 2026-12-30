package com.yowyob.tiibntick.core.auth.application.port.in;

import com.yowyob.tiibntick.core.auth.domain.model.IdentityScope;
import java.util.UUID;
import reactor.core.publisher.Mono;

/**
 * Asks whether a person may do something that needs a verified identity (D-262 Q4). Declared here so that any module
 * can ask without depending on {@code tnt-actor-core}; implemented there.
 */
public interface IAccountEligibility {

    /**
     * Completes when the person may proceed; fails with {@link com.yowyob.tiibntick.core.auth.domain.exception.IdentityRequiredException}
     * (403 {@code IDENTITY_REQUIRED}) when the rule of the tenant asks for a verified identity the person does not have.
     * A registry or rules store that cannot be read lets the person through (D-257 Q3), logged.
     */
    Mono<Void> requireIdentity(UUID userId, UUID tenantId, IdentityScope scope);

    /**
     * Completes when the person has accepted the version of the terms of use the tenant requires (or none is required);
     * fails with {@link com.yowyob.tiibntick.core.auth.domain.exception.TermsRequiredException} (403
     * {@code TERMS_REQUIRED}) otherwise. Already included in {@link #requireIdentity}; this one is for sensitive actions
     * that ask for no identity (D-377). A store that cannot be read lets the person through.
     */
    default Mono<Void> requireTerms(UUID userId, UUID tenantId) {
        return Mono.empty();
    }

    /**
     * Completes when the person has a verified identity, whatever the switches of the tenant (an action that is
     * always reserved to verified people, such as announcing a cash on delivery, D-373); fails with
     * {@link com.yowyob.tiibntick.core.auth.domain.exception.IdentityRequiredException} otherwise. A registry that
     * cannot be read lets the person through (D-257 Q3), logged. The default lets everybody through: the
     * implementation in {@code tnt-actor-core} is the one that checks.
     */
    default Mono<Void> requireVerifiedIdentity(UUID userId, IdentityScope scope) {
        return Mono.empty();
    }

    /**
     * D-368: a parcel declared above the threshold chosen by the administrator needs a verified identity of the person
     * who sends it (403 {@code IDENTITY_REQUIRED}, scope {@code DECLARED_VALUE}). Nothing is asked for a value at or
     * below the threshold, or without value. Lets everyone through by default (narrow tests).
     */
    default Mono<Void> requireIdentityForDeclaredValue(UUID userId, UUID tenantId, java.math.BigDecimal declaredValue) {
        return Mono.empty();
    }
}
