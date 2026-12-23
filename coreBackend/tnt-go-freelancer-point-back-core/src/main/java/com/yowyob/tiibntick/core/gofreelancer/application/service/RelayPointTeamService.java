package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointTeamRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.RelayTeamException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointTeamMember;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.freelancer.FreelancerStatus;
import com.yowyob.tiibntick.core.roles.domain.model.TntRole;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * The team of a relay point (chantier "POINT and Market roles"): who works at the counter, who manages with the owner,
 * who drives. Every route works on the caller's <b>current</b> relay point (the point of his token's agency, else the
 * most recent), never on an identifier of the request.
 *
 * <p>Rules: the owner (by ownership) does everything; a manager ({@code relay-point-team:manage}) adds and removes
 * counter operators and drivers but cannot add, remove or change another manager; a person is added once per role;
 * a driver needs an approved, active courier profile, whatever his contract (PERMANENT employee or INDEPENDENT).
 * The TiiBnTick role is granted best-effort next to the row ({@link RelayPointRoleGrants}); POINT decides from the row.
 */
@Service
@RequiredArgsConstructor
public class RelayPointTeamService {

    /** Roles a team row may carry; the owner is never a row (ownership), and a manager is the owner's to appoint. */
    static final Set<String> TEAM_ROLES = Set.of("RELAY_POINT_MANAGER", "RELAY_OPERATOR", "RELAY_POINT_DRIVER");

    private final RelayPointAccessGuard guard;
    private final GofpRelayPointTeamRepository team;
    private final GofpUserRepository users;
    private final GofpFreelancerRepository freelancers;
    private final RelayPointRoleGrants grants;

    /** Who is added: the e-mail of a TiiBnTick account, or the id of a courier picked in the fleet's driver list. */
    public record NewMember(String email, UUID driverId, String roleCode, String contractType) {}

    /** What the screen shows of a member: names only, no contact details. */
    public record MemberView(UUID id, UUID userId, String firstName, String lastName, String roleCode,
                             String contractType, String source, Instant createdAt) {}

    /** The caller's own place on his current point, for the screens' navigation. */
    public record MyPlace(UUID relayPointId, boolean owner, Set<String> roles, Set<String> permissions) {}

    public Mono<MyPlace> myPlace(TntSecurityContext ctx) {
        return guard.currentAccess(ctx).flatMap(a -> memberRoles(a.point(), ctx).map(roles ->
                new MyPlace(a.point().getId(), a.authority().owner(), roles, a.authority().held())));
    }

    private Mono<Set<String>> memberRoles(GofpRelayPoint rp, TntSecurityContext ctx) {
        return team.findActiveByUserId(ctx.userId())
                .filter(m -> rp.getId().equals(m.getRelayPointId()))
                .map(GofpRelayPointTeamMember::getRoleCode)
                .collect(java.util.stream.Collectors.toCollection(java.util.TreeSet::new))
                .map(s -> (Set<String>) s);
    }

    public Flux<MemberView> list(TntSecurityContext ctx) {
        return guard.currentAccess(ctx)
                .switchIfEmpty(Mono.error(RelayTeamException::noRelayPoint))
                .flatMap(a -> a.authority().hasPermission("relay-point-team", "read")
                        ? Mono.just(a.point())
                        : Mono.<GofpRelayPoint>error(new AccessDeniedException("Your role does not allow this on this relay point")))
                .flatMapMany(rp -> team.findActiveByRelayPointId(rp.getId()))
                .concatMap(this::view);
    }

    private Mono<MemberView> view(GofpRelayPointTeamMember m) {
        return users.findByCoreUserId(m.getUserId())
                .map(u -> new MemberView(m.getId(), m.getUserId(), u.getFirstName(), u.getLastName(), m.getRoleCode(),
                        m.getContractType(), m.getSource(), m.getCreatedAt()))
                .defaultIfEmpty(new MemberView(m.getId(), m.getUserId(), null, null, m.getRoleCode(),
                        m.getContractType(), m.getSource(), m.getCreatedAt()));
    }

    public Mono<MemberView> add(TntSecurityContext ctx, NewMember body) {
        return teamAccess(ctx).flatMap(a -> {
            String role = body.roleCode();
            if (role == null || !TEAM_ROLES.contains(role)) {
                return Mono.error(RelayTeamException.invalidRole(role));
            }
            requireMayTouch(a, role);
            boolean driver = "RELAY_POINT_DRIVER".equals(role);
            if (driver && !isContract(body.contractType())) {
                return Mono.error(RelayTeamException.contractRequired());
            }
            return resolveUser(body, driver)
                    .flatMap(userId -> team.findActive(a.point().getId(), userId, role)
                            .flatMap(existing -> Mono.<GofpRelayPointTeamMember>error(RelayTeamException.alreadyMember()))
                            .switchIfEmpty(Mono.defer(() -> insert(a.point(), userId, role,
                                    driver ? body.contractType() : null, GofpRelayPointTeamMember.SOURCE_TEAM, ctx))))
                    .flatMap(this::view);
        });
    }

    public Mono<Void> revoke(TntSecurityContext ctx, UUID memberId) {
        return teamAccess(ctx).flatMap(a -> memberOf(a, memberId).flatMap(m -> {
            requireMayTouch(a, m.getRoleCode());
            return end(a.point(), m, ctx);
        }));
    }

    public Mono<MemberView> changeRole(TntSecurityContext ctx, UUID memberId, String newRole, String contractType) {
        return teamAccess(ctx).flatMap(a -> memberOf(a, memberId).flatMap(m -> {
            if (newRole == null || !TEAM_ROLES.contains(newRole)) {
                return Mono.error(RelayTeamException.invalidRole(newRole));
            }
            requireMayTouch(a, m.getRoleCode());
            requireMayTouch(a, newRole);
            boolean driver = "RELAY_POINT_DRIVER".equals(newRole);
            String contract = driver ? (contractType != null ? contractType : m.getContractType()) : null;
            if (driver && !isContract(contract)) {
                return Mono.error(RelayTeamException.contractRequired());
            }
            if (newRole.equals(m.getRoleCode())) {
                return view(m);
            }
            return team.findActive(a.point().getId(), m.getUserId(), newRole)
                    .flatMap(existing -> Mono.<GofpRelayPointTeamMember>error(RelayTeamException.alreadyMember()))
                    .switchIfEmpty(Mono.defer(() -> driver ? checkDriverProfile(m.getUserId()).then(Mono.just(m)) : Mono.just(m))
                            .flatMap(old -> end(a.point(), old, ctx).then(insert(a.point(), old.getUserId(), newRole,
                                    contract, GofpRelayPointTeamMember.SOURCE_TEAM, ctx))))
                    .flatMap(this::view);
        }));
    }

    // ── Fleet and owner hooks ─────────────────────────────────────────────

    /**
     * A courier has been put at the wheel of a vehicle of this point: he becomes a driver of the point (an
     * INDEPENDENT one, source FLEET) unless he already is. Best-effort on the role; the row is what POINT trusts.
     */
    public Mono<Void> driverAssigned(TntSecurityContext ctx, GofpRelayPoint rp, UUID coreFreelancerId) {
        return freelancers.findByCoreFreelancerId(coreFreelancerId)
                .filter(f -> f.getCoreUserId() != null)
                .flatMap(f -> team.findActive(rp.getId(), f.getCoreUserId(), "RELAY_POINT_DRIVER")
                        .switchIfEmpty(Mono.defer(() -> insert(rp, f.getCoreUserId(), "RELAY_POINT_DRIVER",
                                GofpRelayPointTeamMember.INDEPENDENT, GofpRelayPointTeamMember.SOURCE_FLEET, ctx))))
                .then();
    }

    /**
     * A courier no longer drives any vehicle of this point: a driver who was only there through the fleet (source FLEET)
     * leaves the team; one added through the team routes stays.
     */
    public Mono<Void> driverReleased(TntSecurityContext ctx, GofpRelayPoint rp, UUID coreFreelancerId,
                                     boolean stillDrivesAVehicleOfThePoint) {
        if (stillDrivesAVehicleOfThePoint || coreFreelancerId == null) {
            return Mono.empty();
        }
        return freelancers.findByCoreFreelancerId(coreFreelancerId)
                .filter(f -> f.getCoreUserId() != null)
                .flatMap(f -> team.findActive(rp.getId(), f.getCoreUserId(), "RELAY_POINT_DRIVER"))
                .filter(m -> GofpRelayPointTeamMember.SOURCE_FLEET.equals(m.getSource()))
                .flatMap(m -> end(rp, m, ctx))
                .then();
    }

    /** The owner role, granted when the point is created or adopted. Idempotent, best-effort, never fails the save. */
    public Mono<Void> ensureOwnerRole(TntSecurityContext ctx, GofpRelayPoint rp) {
        if (ctx == null || ctx.userId() == null || rp == null) {
            return Mono.empty();
        }
        return grants.grant(ctx.tenantId(), ctx.userId(), TntRole.RELAY_POINT_OWNER.code(), rp.getKernelOrganizationId())
                .then();
    }

    // ── helpers ───────────────────────────────────────────────────────────

    private Mono<RelayPointAccessGuard.Access> teamAccess(TntSecurityContext ctx) {
        return guard.currentAccess(ctx)
                .switchIfEmpty(Mono.error(RelayTeamException::noRelayPoint))
                .flatMap(a -> a.authority().hasPermission("relay-point-team", "manage")
                        ? Mono.just(a)
                        : Mono.<RelayPointAccessGuard.Access>error(new AccessDeniedException(
                                "Your role does not allow this on this relay point")));
    }

    private Mono<GofpRelayPointTeamMember> memberOf(RelayPointAccessGuard.Access a, UUID memberId) {
        return team.findById(memberId)
                .filter(m -> GofpRelayPointTeamMember.ACTIVE.equals(m.getStatus())
                        && a.point().getId().equals(m.getRelayPointId()))
                .switchIfEmpty(Mono.error(RelayTeamException::memberNotFound));
    }

    /** A manager is the owner's (or staff's) to appoint, change and remove; a manager cannot touch managers. */
    private static void requireMayTouch(RelayPointAccessGuard.Access a, String roleCode) {
        if ("RELAY_POINT_MANAGER".equals(roleCode) && !(a.authority().owner() || a.authority().staff())) {
            throw RelayTeamException.forbidden("Only the owner can add, change or remove a manager");
        }
    }

    private static boolean isContract(String c) {
        return GofpRelayPointTeamMember.PERMANENT.equals(c) || GofpRelayPointTeamMember.INDEPENDENT.equals(c);
    }

    private Mono<UUID> resolveUser(NewMember body, boolean driver) {
        if (body.driverId() != null) {
            return freelancers.findByCoreFreelancerId(body.driverId())
                    .switchIfEmpty(Mono.error(RelayTeamException::userNotFound))
                    .flatMap(f -> eligibleCourier(f.getCoreUserId(), f));
        }
        if (body.email() == null || body.email().isBlank()) {
            return Mono.error(RelayTeamException.userNotFound());
        }
        return users.findByEmail(body.email().trim())
                .switchIfEmpty(Mono.error(RelayTeamException::userNotFound))
                .flatMap(u -> driver ? checkDriverProfile(u.getCoreUserId()).thenReturn(u.getCoreUserId())
                        : Mono.just(u.getCoreUserId()));
    }

    private Mono<UUID> eligibleCourier(UUID userId, com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer f) {
        return f.getStatus() == FreelancerStatus.APPROVED && Boolean.TRUE.equals(f.getIsActive()) && userId != null
                ? Mono.just(userId)
                : Mono.error(RelayTeamException.notEligible("This courier is not approved or not active"));
    }

    private Mono<Void> checkDriverProfile(UUID userId) {
        return freelancers.findByCoreUserId(userId)
                .switchIfEmpty(Mono.error(() -> RelayTeamException.notEligible("This person has no courier profile")))
                .flatMap(f -> eligibleCourier(userId, f))
                .then();
    }

    private Mono<GofpRelayPointTeamMember> insert(GofpRelayPoint rp, UUID userId, String role, String contract,
                                                  String source, TntSecurityContext ctx) {
        if (userId == null) {
            return Mono.error(RelayTeamException.userNotFound());
        }
        return grants.grant(ctx.tenantId(), userId, role, rp.getKernelAgencyId())
                .map(java.util.Optional::of)
                .defaultIfEmpty(java.util.Optional.empty())
                .flatMap(assignment -> team.save(GofpRelayPointTeamMember.builder()
                        .relayPointId(rp.getId()).userId(userId).roleCode(role)
                        .contractType(contract).status(GofpRelayPointTeamMember.ACTIVE).source(source)
                        .roleAssignmentId(assignment.orElse(null)).invitedBy(ctx.userId())
                        .createdAt(Instant.now()).build()));
    }

    private Mono<Void> end(GofpRelayPoint rp, GofpRelayPointTeamMember m, TntSecurityContext ctx) {
        m.setStatus(GofpRelayPointTeamMember.REVOKED);
        m.setRevokedAt(Instant.now());
        return team.save(m)
                .then(grants.revoke(ctx.tenantId(), m.getRoleAssignmentId()));
    }
}
