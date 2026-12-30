package com.yowyob.tiibntick.core.marketback.application.security;

import com.yowyob.tiibntick.core.auth.application.port.in.ResolveCurrentUserUseCase;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketListingRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketOwnershipRepository;
import com.yowyob.tiibntick.core.roles.domain.exception.TntRoleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Optional;
import java.util.UUID;

/**
 * Ownership of Market resources (decision D-233): a provider acts only on their own listings, offers, campaigns and
 * orders received; a buyer only on their own orders and quote requests. Same mode as {@link MarketAccess}; a call with
 * no end user and a platform administrator are never refused.
 *
 * <ul>
 *   <li><b>Created after D-233</b>: the creator account is recorded at creation; that account, or an account of the
 *       same organization, owns the resource.</li>
 *   <li><b>Created before</b> (no record): the person must be the party the resource names ({@link MarketIdentity});
 *       the first such action records them as owner.</li>
 * </ul>
 */
@Component
public class MarketOwnership {

    private static final Logger log = LoggerFactory.getLogger(MarketOwnership.class);

    public static final String LISTING = "LISTING";
    public static final String CAMPAIGN = "CAMPAIGN";
    public static final String CONTRACT = "CONTRACT";
    public static final String QUOTE_REQUEST = "QUOTE_REQUEST";
    public static final String ORDER = "ORDER";

    private final ResolveCurrentUserUseCase users;
    private final MarketAccess access;
    private final IMarketOwnershipRepository owners;
    private final IMarketListingRepository listings;
    private final MarketIdentity identity;

    public MarketOwnership(ResolveCurrentUserUseCase users, MarketAccess access, IMarketOwnershipRepository owners,
                           IMarketListingRepository listings, MarketIdentity identity) {
        this.users = users;
        this.access = access;
        this.owners = owners;
        this.listings = listings;
        this.identity = identity;
    }

    /**
     * Records the caller as the creator of a resource. Audit 2026-12-25 (LMA-033): a failure is no longer swallowed, so
     * the creation fails with it (and rolls back where it is transactional) instead of leaving a resource nobody owns.
     * A call with no end user records nothing: there is no one to own it.
     */
    public Mono<Void> recordOwner(String type, UUID id, String tenantId) {
        return users.resolveCurrentContextOrAnonymous().flatMap(ctx -> ctx.userId() == null
                        ? Mono.<Void>empty()
                        : owners.record(type, id, tenantId, ctx.userId(), ctx.organizationId()))
                .doOnError(e -> log.error("Owner of {} {} was not recorded: {}", type, id, e.toString()));
    }

    /**
     * The caller must own the resource. {@code storedActorId} is the provider or client id the resource stores, used
     * only for a resource created before ownership was recorded.
     */
    public Mono<Void> requireOwner(String type, UUID id, UUID storedActorId) {
        return users.resolveCurrentContextOrAnonymous().flatMap(ctx -> {
            if (ctx.userId() == null) {
                return Mono.<Void>empty();
            }
            return access.isPlatformAdmin().flatMap(admin -> Boolean.TRUE.equals(admin)
                    ? Mono.<Void>empty()
                    : owners.find(type, id).map(Optional::of).defaultIfEmpty(Optional.empty())
                            .flatMap(found -> found.isPresent()
                                    ? (matches(found.get(), ctx) ? Mono.<Void>empty() : deny(type, ctx))
                                    : legacy(type, id, storedActorId, ctx)));
        });
    }

    /** The caller must be, or act for, this provider or party (an actor id stored on the resource). */
    public Mono<Void> requireActor(UUID actorId, String tenantId) {
        return requireAny(null, null, tenantId, actorId);
    }

    /** The caller must be, or act for, one of these two parties (the two sides of a contract being created). */
    public Mono<Void> requireAnyActor(UUID first, UUID second, String tenantId) {
        return requireAny(null, null, tenantId, first, second);
    }

    /**
     * The caller must be the recorded owner of the resource ({@code type}, {@code id}; skipped when {@code type} is
     * null) or be, or act for, one of the {@code actors} the resource names.
     */
    public Mono<Void> requireAny(String type, UUID id, String tenantId, UUID... actors) {
        return users.resolveCurrentContextOrAnonymous().flatMap(ctx -> {
            if (ctx.userId() == null) {
                return Mono.<Void>empty();
            }
            return access.isPlatformAdmin().flatMap(admin -> {
                if (Boolean.TRUE.equals(admin)) {
                    return Mono.<Void>empty();
                }
                Mono<Boolean> recorded = type == null
                        ? Mono.just(false)
                        : owners.find(type, id).map(owner -> matches(owner, ctx)).defaultIfEmpty(false);
                return recorded.flatMap(isOwner -> Boolean.TRUE.equals(isOwner)
                        ? Mono.<Void>empty()
                        : Flux.fromArray(actors).filter(java.util.Objects::nonNull)
                                .concatMap(actor -> isParty(ctx, actor, tenantId))
                                .any(Boolean::booleanValue)
                                .flatMap(party -> Boolean.TRUE.equals(party)
                                        ? Mono.<Void>empty()
                                        : deny(type == null ? "PARTY" : type, ctx)));
            });
        });
    }

    private Mono<Boolean> isParty(TntSecurityContext ctx, UUID actorId, String tenantId) {
        return identity.controls(ctx, actorId).flatMap(controls -> Boolean.TRUE.equals(controls)
                ? Mono.just(true)
                : ownsListingOf(actorId, tenantId, ctx));
    }

    private Mono<Void> legacy(String type, UUID id, UUID storedActorId, TntSecurityContext ctx) {
        return identity.controls(ctx, storedActorId).flatMap(controls -> {
            if (!Boolean.TRUE.equals(controls)) {
                return deny(type, ctx);
            }
            return owners.record(type, id, ctx.tenantId() == null ? null : ctx.tenantId().toString(),
                    ctx.userId(), ctx.organizationId()).onErrorResume(e -> Mono.empty());
        });
    }

    /**
     * Audit 2026-12-25 (LMA-003): platform-wide figures and lists belong to the platform administrators. Like every
     * check here, a call with no end user attached (internal) is not refused.
     */
    public Mono<Void> requireAdmin() {
        return users.resolveCurrentContextOrAnonymous().flatMap(ctx -> {
            if (ctx.userId() == null) {
                return Mono.<Void>empty();
            }
            return access.isPlatformAdmin().flatMap(admin -> Boolean.TRUE.equals(admin)
                    ? Mono.<Void>empty()
                    : access.refuse(String.valueOf(ctx.userId()),
                            new TntRoleException("ROLE_FORBIDDEN", "Access denied: reserved to the platform administrators."),
                            "access to platform-wide Market data"));
        });
    }

    private Mono<Boolean> ownsListingOf(UUID providerId, String tenantId, TntSecurityContext ctx) {
        if (providerId == null || tenantId == null) {
            return Mono.just(false);
        }
        return listings.findByProviderIdAndTenantId(providerId, tenantId)
                .flatMap(listing -> owners.find(LISTING, listing.getId().value()))
                .map(owner -> matches(owner, ctx))
                .defaultIfEmpty(false);
    }

    private static boolean matches(IMarketOwnershipRepository.Owner owner, TntSecurityContext ctx) {
        return ctx.userId().equals(owner.userId())
                || (owner.organizationId() != null && owner.organizationId().equals(ctx.organizationId()));
    }

    private Mono<Void> deny(String type, TntSecurityContext ctx) {
        String what = switch (type) {
            case LISTING -> "listing";
            case CAMPAIGN -> "campaign";
            case CONTRACT -> "contract";
            case QUOTE_REQUEST -> "quote request";
            case ORDER -> "order";
            default -> "provider or party";
        };
        return access.refuse(String.valueOf(ctx.userId()),
                new TntRoleException("ROLE_FORBIDDEN", "Access denied: this " + what + " belongs to someone else."),
                "access to a " + what + " that is not theirs");
    }
}
