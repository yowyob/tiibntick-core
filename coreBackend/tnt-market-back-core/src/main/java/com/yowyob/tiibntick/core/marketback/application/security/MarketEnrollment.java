package com.yowyob.tiibntick.core.marketback.application.security;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketListingRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketOwnershipRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Set;

/**
 * Lets people who already are Market users take their role without an administrator (D-233).
 * <ul>
 *   <li><b>Provider functions</b>: a person who is evidently a provider (they created a listing, or a listing's
 *       provider id designates them) receives {@code MARKET_PROVIDER} the first time they use a provider function.
 *       Anyone else is not enrolled: they must create a listing first.</li>
 *   <li><b>Buyer functions</b>: any identified account may buy; {@code CLIENT} is granted the first time (it can be
 *       switched off with {@code tnt.market.permissions.auto-enroll-buyers=false}, then the role must come from the
 *       client profile).</li>
 * </ul>
 */
@Component
public class MarketEnrollment {

    private static final Logger log = LoggerFactory.getLogger(MarketEnrollment.class);

    static final Set<String> PROVIDER_PERMISSIONS = Set.of("market-listing:write", "market-offer:write",
            "market-campaign:write", "market-contract:write", "market-quote:respond", "market-order:manage");
    static final Set<String> BUYER_PERMISSIONS = Set.of("market-order:create", "market-quote:create",
            "market-review:create", "market-contract:sign");

    private final MarketProviderRoleGrants grants;
    private final IMarketOwnershipRepository owners;
    private final IMarketListingRepository listings;
    private final MarketIdentity identity;
    private final boolean autoEnrollBuyers;

    public MarketEnrollment(MarketProviderRoleGrants grants, IMarketOwnershipRepository owners,
                            IMarketListingRepository listings, MarketIdentity identity,
                            @Value("${tnt.market.permissions.auto-enroll-buyers:true}") boolean autoEnrollBuyers) {
        this.grants = grants;
        this.owners = owners;
        this.listings = listings;
        this.identity = identity;
        this.autoEnrollBuyers = autoEnrollBuyers;
    }

    /** {@code true} when the person was given (or already held) the role that carries this permission. */
    public Mono<Boolean> enroll(String resource, String action, TntSecurityContext ctx) {
        String permission = resource + ":" + action;
        if (PROVIDER_PERMISSIONS.contains(permission)) {
            return isKnownProvider(ctx).flatMap(known -> known
                    ? grants.grant(ctx.tenantId(), ctx.userId(), MarketProviderRoleGrants.PROVIDER_ROLE)
                            .doOnNext(ok -> { if (ok) log.info("MARKET_PROVIDER granted to existing provider {}", ctx.userId()); })
                    : Mono.just(false));
        }
        if (BUYER_PERMISSIONS.contains(permission) && autoEnrollBuyers) {
            return grants.grant(ctx.tenantId(), ctx.userId(), MarketProviderRoleGrants.BUYER_ROLE);
        }
        return Mono.just(false);
    }

    private Mono<Boolean> isKnownProvider(TntSecurityContext ctx) {
        if (ctx.tenantId() == null) {
            return Mono.just(false);
        }
        String tenant = ctx.tenantId().toString();
        return owners.ownsAny("LISTING", ctx.userId()).flatMap(created -> created
                ? Mono.just(true)
                : identity.all(ctx).flatMap(ids -> Flux.fromIterable(ids)
                        .concatMap(id -> listings.existsByProviderIdAndTenantId(id, tenant))
                        .any(Boolean::booleanValue)));
    }
}
