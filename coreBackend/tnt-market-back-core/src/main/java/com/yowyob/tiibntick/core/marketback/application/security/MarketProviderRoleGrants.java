package com.yowyob.tiibntick.core.marketback.application.security;

import com.yowyob.tiibntick.core.auth.application.port.in.ResolveCurrentUserUseCase;
import com.yowyob.tiibntick.core.roles.application.port.in.AssignTntRoleUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Grants the Market roles ({@code MARKET_PROVIDER}, {@code CLIENT}) to a person. Best effort: a failure is logged and
 * reported as {@code false}, never thrown, because the call that triggered it is already legitimate. Idempotent (the
 * role assignment returns the existing one). Nothing happens when no end user is attached to the call.
 */
@Component
public class MarketProviderRoleGrants {

    private static final Logger log = LoggerFactory.getLogger(MarketProviderRoleGrants.class);
    static final String PROVIDER_ROLE = "MARKET_PROVIDER";
    static final String BUYER_ROLE = "CLIENT";

    private final ResolveCurrentUserUseCase users;
    private final AssignTntRoleUseCase assign;

    public MarketProviderRoleGrants(ResolveCurrentUserUseCase users, AssignTntRoleUseCase assign) {
        this.users = users;
        this.assign = assign;
    }

    /** The first listing of a person makes them a provider. */
    public Mono<Void> grantToCurrentUser(String tenantId) {
        return users.resolveCurrentContextOrAnonymous().flatMap(ctx -> {
            if (ctx.userId() == null) {
                return Mono.<Void>empty();
            }
            UUID tenant = parse(tenantId) != null ? parse(tenantId) : ctx.tenantId();
            return grant(tenant, ctx.userId(), PROVIDER_ROLE).then();
        });
    }

    /** {@code true} when the person holds the role afterwards (new or already held). */
    public Mono<Boolean> grant(UUID tenant, UUID userId, String role) {
        if (tenant == null || userId == null) {
            return Mono.just(false);
        }
        return assign.assignRole(tenant, userId, role, tenant)
                .thenReturn(true)
                .onErrorResume(e -> {
                    log.warn("Market role {} was not granted to user {}: {}", role, userId, e.toString(), e);
                    return Mono.just(false);
                });
    }

    private static UUID parse(String value) {
        try {
            return value == null ? null : UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
