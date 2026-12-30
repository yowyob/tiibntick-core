package com.yowyob.tiibntick.core.auth.application.port.in;

import com.yowyob.tiibntick.core.auth.domain.model.IdentityScope;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import reactor.core.publisher.Mono;

/**
 * One line for a controller that must ask for a verified identity: {@code IdentityGuard.require(eligibility, ctx, scope)}.
 * An absent eligibility service (module tests, or {@code tnt-actor-core} not wired) or an absent caller asks nothing.
 */
public final class IdentityGuard {

    private IdentityGuard() {
    }

    /** Same shape, for the sensitive actions that ask for the terms of use only (create a parcel, D-377). */
    public static Mono<Void> requireTerms(IAccountEligibility eligibility, TntSecurityContext ctx) {
        if (eligibility == null || ctx == null || ctx.userId() == null) {
            return Mono.empty();
        }
        return eligibility.requireTerms(ctx.userId(), ctx.tenantId());
    }

    public static Mono<Void> require(IAccountEligibility eligibility, TntSecurityContext ctx, IdentityScope scope) {
        if (eligibility == null || ctx == null || ctx.userId() == null) {
            return Mono.empty();
        }
        return eligibility.requireIdentity(ctx.userId(), ctx.tenantId(), scope);
    }

    /** D-368: the caller who declares a value above the administrator's threshold must have a verified identity. */
    public static Mono<Void> requireForDeclaredValue(IAccountEligibility eligibility, TntSecurityContext ctx,
                                                     java.math.BigDecimal declaredValue) {
        if (eligibility == null || ctx == null || ctx.userId() == null || declaredValue == null) {
            return Mono.empty();
        }
        return eligibility.requireIdentityForDeclaredValue(ctx.userId(), ctx.tenantId(), declaredValue);
    }
}
