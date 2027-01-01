package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointTeamRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointTeamMember;
import com.yowyob.tiibntick.common.security.PermissionMatcher;
import com.yowyob.tiibntick.core.roles.domain.model.TntRole;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.relaypoint.RelayPointStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Comparator;
import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Who may act on a relay point and on the parcels it holds.
 *
 * <p>Ownership link: the caller's token {@code userId} is the {@code coreUserId} of a
 * {@link GofpFreelancer}; a relay point belongs to the freelancer whose
 * {@code coreFreelancerId} it carries ({@code gofp_relay_points.core_freelancer_id} is a
 * foreign key to {@code gofp_freelancers.core_freelancer_id}). The owner is always derived
 * from the caller, never from a request body.
 *
 * <ul>
 *   <li>creating or editing a relay point, its storage and its activity flag: its owner or staff;</li>
 *   <li>approval (status) and deletion: staff only;</li>
 *   <li>a relay point created by its owner starts {@code PENDING} and inactive; status, activity,
 *       rating and counters are never taken from the owner's body;</li>
 *   <li>the deposits of a relay point: its owner or staff; the deposits of a client: that client or staff.</li>
 * </ul>
 * Staff = {@code TNT_ADMIN} or {@code SUPPORT_AGENT} ({@link DeliveryStatusApplicationService#isStaff}).
 */
@Component
@RequiredArgsConstructor
public class RelayPointAccessGuard {

    private final GofpRelayPointRepository relayPoints;
    private final GofpFreelancerRepository freelancers;
    private final GofpRelayPointTeamRepository team;

    /**
     * What the caller may do on one relay point (chantier "POINT and Market roles"). Staff may do everything; the
     * owner holds the permissions of {@code RELAY_POINT_OWNER} by <b>ownership</b> (no role assignment is needed, so no
     * existing owner is locked out); a team member holds those of the role(s) he was given on this point. The role
     * definitions are the {@link TntRole} enum, the single source of the permissions, never a role code compared here.
     */
    public record Authority(boolean staff, boolean owner, Set<String> held) {
        public boolean hasPermission(String resource, String action) {
            return staff || PermissionMatcher.matchesAny(held, resource, action);
        }
    }

    /** A relay point and what the caller may do on it. */
    public record Access(GofpRelayPoint point, Authority authority) {}

    public static boolean isStaff(TntSecurityContext ctx) {
        return DeliveryStatusApplicationService.isStaff(ctx);
    }

    /** Completes for staff, errors with 403 otherwise. */
    public Mono<Void> requireStaff(TntSecurityContext ctx) {
        return caller(ctx).flatMap(c -> isStaff(ctx)
                ? Mono.<Void>empty()
                : Mono.error(new AccessDeniedException("Reserved to platform staff")));
    }

    /** Completes when the caller is the given user, or staff. */
    public Mono<Void> requireSelfOrStaff(UUID userId, TntSecurityContext ctx) {
        return caller(ctx).flatMap(c -> c.equals(userId) || isStaff(ctx)
                ? Mono.<Void>empty()
                : Mono.error(new AccessDeniedException("These deposits belong to another client")));
    }

    /**
     * The relay point (by its id or its {@code coreRelayPointId}) when the caller owns it or is staff.
     * Unknown relay point → {@link IllegalArgumentException} (404 at the edge).
     */
    public Mono<GofpRelayPoint> requireOwnerOrStaff(UUID idOrHubId, TntSecurityContext ctx) {
        return caller(ctx).flatMap(c -> resolve(idOrHubId)
                .switchIfEmpty(Mono.error(new IllegalArgumentException("Relay point not found: " + idOrHubId)))
                .flatMap(rp -> isStaff(ctx)
                        ? Mono.just(rp)
                        : ownerProfile(ctx).flatMap(owner -> owns(owner, rp)
                                ? Mono.just(rp)
                                : Mono.<GofpRelayPoint>error(new AccessDeniedException(
                                        "This relay point belongs to someone else")))));
    }

    /** The account (user id) of the owner of a relay point: the client and payer of the shipments taken at its counter. */
    public Mono<UUID> ownerUserId(GofpRelayPoint rp) {
        return freelancers.findByCoreFreelancerId(rp.getCoreFreelancerId())
                .map(GofpFreelancer::getCoreUserId)
                .switchIfEmpty(Mono.error(new IllegalStateException("The relay point has no owner account")));
    }

    /** The relay points the caller <b>owns</b>, most recent first (empty when the caller owns none). */
    public Flux<GofpRelayPoint> ownedRelayPoints(TntSecurityContext ctx) {
        return caller(ctx).flatMapMany(c -> freelancers.findByCoreUserId(c)
                .flatMapMany(owner -> relayPoints.findAllByCoreFreelancerId(owner.getCoreFreelancerId()))
                .sort(Comparator.comparing(GofpRelayPoint::getCreatedAt,
                        Comparator.nullsLast(Comparator.<Instant>naturalOrder())).reversed()));
    }

    /** The relay points where the caller is an active team member, most recent first. */
    private Flux<GofpRelayPoint> memberRelayPoints(UUID userId) {
        return team.findActiveByUserId(userId)
                .map(GofpRelayPointTeamMember::getRelayPointId)
                .distinct()
                .concatMap(relayPoints::findById);
    }

    /**
     * The relay points the caller works on: the ones he owns, then the ones where he is an active team member, most
     * recent first, each once.
     */
    public Flux<GofpRelayPoint> myRelayPoints(TntSecurityContext ctx) {
        return caller(ctx).flatMapMany(c -> Flux.concat(ownedRelayPoints(ctx), memberRelayPoints(c))
                .collectMap(GofpRelayPoint::getId, rp -> rp, LinkedHashMap::new)
                .flatMapMany(m -> Flux.fromIterable(m.values()))
                .sort(Comparator.comparing(GofpRelayPoint::getCreatedAt,
                        Comparator.nullsLast(Comparator.<Instant>naturalOrder())).reversed()));
    }

    /** The relay points the caller works on where he holds {@code needed} (the permission is a literal at the call site). */
    public Flux<GofpRelayPoint> myRelayPointsWith(TntSecurityContext ctx, Predicate<Authority> needed) {
        return myRelayPoints(ctx).filterWhen(rp -> authorityOn(rp, ctx).map(needed::test));
    }

    /** What the caller may do on this relay point: staff, owner (by ownership) and/or the roles of his membership. */
    public Mono<Authority> authorityOn(GofpRelayPoint rp, TntSecurityContext ctx) {
        if (isStaff(ctx)) {
            return Mono.just(new Authority(true, false, Set.of()));
        }
        return caller(ctx).flatMap(c -> freelancers.findByCoreUserId(c)
                .map(f -> owns(f, rp)).defaultIfEmpty(false)
                .flatMap(owner -> team.findActiveByUserId(c)
                        .filter(m -> rp.getId() != null && rp.getId().equals(m.getRelayPointId()))
                        .collectList()
                        .map(rows -> {
                            Set<String> held = new HashSet<>();
                            if (owner) {
                                held.addAll(TntRole.RELAY_POINT_OWNER.defaultPermissions());
                            }
                            for (GofpRelayPointTeamMember m : rows) {
                                if (TntRole.isKnownRole(m.getRoleCode())) {
                                    held.addAll(TntRole.fromCode(m.getRoleCode()).defaultPermissions());
                                }
                            }
                            return new Authority(false, owner, held);
                        })));
    }

    /**
     * The point as the caller may see it (D-414, D-415): labelled with what he is on it ({@code callerOwner}, his team
     * {@code callerRoles} on this very point), and — when his role does not hold {@code relay-point:read} (a driver, whose
     * role reads the fleet only) — reduced to the card he needs to work: identity, name, state and addresses. The owner's
     * contact details, rating, quotas, capacity, hours and prices are left out. Read-only; it grants nothing. Staff are
     * left as they are.
     */
    public Mono<GofpRelayPoint> withCallerRole(GofpRelayPoint rp, TntSecurityContext ctx) {
        if (isStaff(ctx)) {
            return Mono.just(rp);
        }
        return authorityOn(rp, ctx).flatMap(authority -> caller(ctx).flatMapMany(team::findActiveByUserId)
                .filter(m -> rp.getId() != null && rp.getId().equals(m.getRelayPointId()))
                .map(GofpRelayPointTeamMember::getRoleCode)
                .collect(java.util.stream.Collectors.toCollection(java.util.TreeSet::new))
                .map(roles -> {
                    GofpRelayPoint out = authority.hasPermission("relay-point", "read") ? rp : reduced(rp);
                    out.setCallerOwner(authority.owner());
                    out.setCallerRoles(roles);
                    return out;
                }));
    }

    /** What a member who may not read the point keeps of it: the card to find it and work in it, nothing commercial. */
    static GofpRelayPoint reduced(GofpRelayPoint rp) {
        return GofpRelayPoint.builder().id(rp.getId()).coreRelayPointId(rp.getCoreRelayPointId())
                .kernelOrganizationId(rp.getKernelOrganizationId()).kernelAgencyId(rp.getKernelAgencyId())
                .name(rp.getName()).status(rp.getStatus()).isActive(rp.getIsActive())
                .postalAddressId(rp.getPostalAddressId()).physicalAccessAddressId(rp.getPhysicalAccessAddressId())
                .build();
    }

    /**
     * The relay point (by id or hub id) with the caller's authority on it. Unknown point → {@link IllegalArgumentException}
     * (404 at the edge); a point where the caller is neither owner nor member nor staff → 403, so that another point's
     * existence is not told apart from a refusal.
     */
    public Mono<Access> accessTo(UUID idOrHubId, TntSecurityContext ctx) {
        return caller(ctx).flatMap(c -> resolve(idOrHubId)
                .switchIfEmpty(Mono.error(new IllegalArgumentException("Relay point not found: " + idOrHubId)))
                .flatMap(rp -> authorityOn(rp, ctx).flatMap(a -> a.staff() || a.owner() || !a.held().isEmpty()
                        ? Mono.just(new Access(rp, a))
                        : Mono.<Access>error(new AccessDeniedException("This relay point belongs to someone else")))));
    }

    /** The point, once the caller holds the permission {@code needed} (written as a literal at the call site). */
    public Mono<GofpRelayPoint> requireOnPoint(UUID idOrHubId, TntSecurityContext ctx, Predicate<Authority> needed) {
        return accessTo(idOrHubId, ctx).flatMap(a -> needed.test(a.authority())
                ? Mono.just(a.point())
                : Mono.<GofpRelayPoint>error(new AccessDeniedException("Your role does not allow this on this relay point")));
    }

    /** The caller's current relay point with his authority on it; empty when he works on none. */
    public Mono<Access> currentAccess(TntSecurityContext ctx) {
        return currentRelayPoint(ctx).flatMap(rp -> authorityOn(rp, ctx).map(a -> new Access(rp, a)));
    }

    /** The caller's current relay point, once he holds {@code needed} on it (403 otherwise, empty when none). */
    public Mono<GofpRelayPoint> currentWith(TntSecurityContext ctx, Predicate<Authority> needed) {
        return currentAccess(ctx).flatMap(a -> needed.test(a.authority())
                ? Mono.just(a.point())
                : Mono.<GofpRelayPoint>error(new AccessDeniedException("Your role does not allow this on this relay point")));
    }

    /**
     * D-225: the relay point the caller is working on. When the token carries an agency ({@code aid}), the caller's
     * relay point of that Kernel agency; otherwise (no {@code aid}, or none matches) the most recent one, as before.
     */
    public Mono<GofpRelayPoint> currentRelayPoint(TntSecurityContext ctx) {
        return myRelayPoints(ctx).collectList().flatMap(all -> Mono.justOrEmpty(pick(all, ctx)));
    }

    private static GofpRelayPoint pick(java.util.List<GofpRelayPoint> mineMostRecentFirst, TntSecurityContext ctx) {
        if (mineMostRecentFirst.isEmpty()) {
            return null;
        }
        UUID aid = ctx != null ? ctx.agencyId() : null;
        if (aid != null) {
            for (GofpRelayPoint rp : mineMostRecentFirst) {
                if (aid.equals(rp.getKernelAgencyId())) {
                    return rp;
                }
            }
        }
        return mineMostRecentFirst.get(0);
    }

    /**
     * Prepares a relay point body for {@code createOrUpdate}. Staff bodies pass unchanged. For anyone
     * else: the owner is the caller; an existing relay point must be theirs and keeps its status,
     * activity, rating and counters; a new one starts {@code PENDING}, inactive, with zero counters.
     */
    public Mono<GofpRelayPoint> prepareWrite(GofpRelayPoint body, TntSecurityContext ctx) {
        return caller(ctx).flatMap(c -> {
            if (isStaff(ctx)) {
                return Mono.just(body);
            }
            return ownerProfile(ctx).flatMap(owner -> {
                Mono<GofpRelayPoint> existing = body.getCoreRelayPointId() == null
                        ? Mono.empty()
                        : relayPoints.findByCoreRelayPointId(body.getCoreRelayPointId());
                return existing
                        .flatMap(rp -> owns(owner, rp)
                                ? Mono.just(keepProtectedFields(body, rp))
                                : Mono.<GofpRelayPoint>error(new AccessDeniedException(
                                        "This relay point belongs to someone else")))
                        .switchIfEmpty(Mono.fromSupplier(() -> asNewPending(body, owner, ctx)));
            });
        });
    }

    /**
     * Prepares the caller's own relay point for an upsert: the caller's most recent relay point is
     * updated when there is one, otherwise a new pending one is created. Never staff-elevated:
     * this is the owner's own entry point.
     */
    public Mono<GofpRelayPoint> prepareMine(GofpRelayPoint body, TntSecurityContext ctx) {
        return ownerProfile(ctx).flatMap(owner -> ownedRelayPoints(ctx).collectList().map(all -> {
            GofpRelayPoint target = target(all, ctx);
            if (target != null) {
                body.setCoreRelayPointId(target.getCoreRelayPointId());
                GofpRelayPoint prepared = keepProtectedFields(body, target);
                if (target.getKernelAgencyId() == null && ctx != null && ctx.agencyId() != null) {
                    // D-225: a point created before D-225 is adopted by the Kernel agency the owner works in
                    prepared.setKernelOrganizationId(ctx.organizationId());
                    prepared.setKernelAgencyId(ctx.agencyId());
                }
                return prepared;
            }
            body.setCoreRelayPointId(null);
            return asNewPending(body, owner, ctx);
        }));
    }

    /**
     * D-225: which relay point an upsert of "mine" updates. No {@code aid}: the most recent one (a creation when there
     * is none), as before. With an {@code aid}: the point of that Kernel agency; else the most recent point not yet
     * tied to any Kernel agency (a point created before D-225, adopted on first use); else a new point, so that an
     * owner with several Kernel agencies gets several relay points.
     */
    private static GofpRelayPoint target(java.util.List<GofpRelayPoint> mineMostRecentFirst, TntSecurityContext ctx) {
        UUID aid = ctx != null ? ctx.agencyId() : null;
        if (aid == null) {
            return mineMostRecentFirst.isEmpty() ? null : mineMostRecentFirst.get(0);
        }
        for (GofpRelayPoint rp : mineMostRecentFirst) {
            if (aid.equals(rp.getKernelAgencyId())) {
                return rp;
            }
        }
        for (GofpRelayPoint rp : mineMostRecentFirst) {
            if (rp.getKernelAgencyId() == null) {
                return rp;
            }
        }
        return null;
    }

    // ── helpers ──────────────────────────────────────────────────────────

    private static GofpRelayPoint keepProtectedFields(GofpRelayPoint body, GofpRelayPoint existing) {
        body.setId(existing.getId());
        body.setCoreFreelancerId(existing.getCoreFreelancerId());
        body.setStatus(existing.getStatus());
        body.setIsActive(existing.getIsActive());
        body.setRating(existing.getRating());
        body.setTotalDeposits(existing.getTotalDeposits());
        body.setSubscriptionId(existing.getSubscriptionId());
        body.setDepositsUsed(existing.getDepositsUsed());
        body.setMaxDeposits(existing.getMaxDeposits());
        // D-225: Kernel ids are never the body's; they stay, and a point created before D-225 takes the caller's
        // when it is adopted (see asAdopted)
        body.setKernelOrganizationId(existing.getKernelOrganizationId());
        body.setKernelAgencyId(existing.getKernelAgencyId());
        // D-185: the declared capacity is the owner's to change; absent from the body = unchanged
        if (body.getParcelCapacity() == null) body.setParcelCapacity(existing.getParcelCapacity());
        if (body.getName() == null) body.setName(existing.getName());
        if (body.getPostalAddressId() == null) body.setPostalAddressId(existing.getPostalAddressId());
        if (body.getPhysicalAccessAddressId() == null) body.setPhysicalAccessAddressId(existing.getPhysicalAccessAddressId());
        if (body.getStorageLength() == null) body.setStorageLength(existing.getStorageLength());
        if (body.getStorageWidth() == null) body.setStorageWidth(existing.getStorageWidth());
        if (body.getStorageHeight() == null) body.setStorageHeight(existing.getStorageHeight());
        if (body.getStorageDimensionUnit() == null) body.setStorageDimensionUnit(existing.getStorageDimensionUnit());
        if (body.getOwnerFirstName() == null) body.setOwnerFirstName(existing.getOwnerFirstName());
        if (body.getOwnerLastName() == null) body.setOwnerLastName(existing.getOwnerLastName());
        if (body.getOwnerEmail() == null) body.setOwnerEmail(existing.getOwnerEmail());
        if (body.getOwnerPhone() == null) body.setOwnerPhone(existing.getOwnerPhone());
        return body;
    }

    private static GofpRelayPoint asNewPending(GofpRelayPoint body, GofpFreelancer owner, TntSecurityContext ctx) {
        body.setId(null);
        // D-225: the Kernel ids come from the caller's token, never from the body
        body.setKernelOrganizationId(ctx != null ? ctx.organizationId() : null);
        body.setKernelAgencyId(ctx != null ? ctx.agencyId() : null);
        if (body.getCoreRelayPointId() == null) body.setCoreRelayPointId(UUID.randomUUID());
        body.setCoreFreelancerId(owner.getCoreFreelancerId());
        body.setStatus(RelayPointStatus.PENDING);
        body.setIsActive(false);
        body.setRating(null);
        body.setTotalDeposits(0);
        body.setSubscriptionId(null);
        body.setDepositsUsed(0);
        body.setMaxDeposits(null);
        return body;
    }

    private Mono<GofpRelayPoint> resolve(UUID idOrHubId) {
        return relayPoints.findById(idOrHubId)
                .switchIfEmpty(Mono.defer(() -> relayPoints.findByCoreRelayPointId(idOrHubId)));
    }

    private Mono<GofpFreelancer> ownerProfile(TntSecurityContext ctx) {
        return caller(ctx).flatMap(c -> freelancers.findByCoreUserId(c)
                .filter(f -> f.getCoreFreelancerId() != null)
                .switchIfEmpty(Mono.error(new AccessDeniedException(
                        "A relay point owner needs a Go Freelancer Point profile"))));
    }

    private static boolean owns(GofpFreelancer owner, GofpRelayPoint rp) {
        return owner.getCoreFreelancerId() != null && owner.getCoreFreelancerId().equals(rp.getCoreFreelancerId());
    }

    private static Mono<UUID> caller(TntSecurityContext ctx) {
        return ctx != null && ctx.userId() != null
                ? Mono.just(ctx.userId())
                : Mono.error(new AccessDeniedException("Authentication required"));
    }
}
