package com.yowyob.tiibntick.core.roles.application.service;

import com.yowyob.tiibntick.core.roles.application.port.in.ManagePlatformAdminsUseCase;
import com.yowyob.tiibntick.core.roles.application.port.out.IPermissionChangeNotifier;
import com.yowyob.tiibntick.core.roles.application.port.out.IPlatformAdminAlertPort;
import com.yowyob.tiibntick.core.roles.application.port.out.PlatformRoleGrantRepository;
import com.yowyob.tiibntick.core.roles.domain.model.PlatformGrantKind;
import com.yowyob.tiibntick.core.roles.domain.model.PlatformRoleGrant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.reactive.TransactionalOperator;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import java.util.List;
import java.util.UUID;

import static com.yowyob.tiibntick.core.roles.domain.model.PlatformRoleGrant.TNT_ADMIN;

/**
 * The registry of TiiBnTick platform administrators (decisions D-159 to D-175, D-211, D-215). The role is held by
 * the account, whatever tenant it logs into, and the Kernel is not written (D-170).
 *
 * <p>Rules: any active TNT_ADMIN grants and revokes ASSIGNED grants; an account of the deployment allow-list
 * ({@code TNT_FIRST_ADMIN_USER_IDS}) is a first administrator: it holds a protected FIRST_ADMIN grant, recorded at its
 * first login, which nobody else revokes while the account stays in the list. There is no platform tenant and no
 * "owner of a tenant" rule any more.
 *
 * @author MANFOUO Braun
 */
public class PlatformAdminService implements ManagePlatformAdminsUseCase {

    private static final Logger log = LoggerFactory.getLogger(PlatformAdminService.class);

    static final String SUPERSEDED_BY_FIRST_ADMIN = "superseded by the FIRST_ADMIN grant";

    private final PlatformRoleGrantRepository repository;
    private final PlatformAdminCache cache;
    private final IPermissionChangeNotifier changeNotifier;
    private final TransactionalOperator transactions;
    private final List<IPlatformAdminAlertPort> alerts;
    private final UUID platformTenantId;
    private final Set<UUID> firstAdminUserIds;
    private final Clock clock;

    public PlatformAdminService(PlatformRoleGrantRepository repository, PlatformAdminCache cache,
                                IPermissionChangeNotifier changeNotifier, TransactionalOperator transactions,
                                List<IPlatformAdminAlertPort> alerts, UUID platformTenantId,
                                Set<UUID> firstAdminUserIds, Clock clock) {
        this.repository = repository;
        this.cache = cache;
        this.changeNotifier = changeNotifier;
        this.transactions = transactions;
        this.alerts = alerts == null ? List.of() : List.copyOf(alerts);
        this.platformTenantId = platformTenantId;
        this.firstAdminUserIds = firstAdminUserIds == null ? Set.of() : Set.copyOf(firstAdminUserIds);
        this.clock = clock;
    }

    // ── resolution ───────────────────────────────────────────────────────

    @Override
    public Mono<Boolean> isPlatformAdmin(UUID userId) {
        if (userId == null) {
            return Mono.just(false);
        }
        Boolean cached = cache.getIfPresent(userId);
        if (cached != null) {
            return Mono.just(cached);
        }
        return repository.findActive(TNT_ADMIN, userId).hasElement()
                .doOnNext(admin -> cache.put(userId, admin));
    }

    @Override
    public boolean isFirstAdminAccount(UUID userId) {
        return userId != null && firstAdminUserIds.contains(userId);
    }

    @Override
    public Set<UUID> firstAdminUserIds() {
        return firstAdminUserIds;
    }

    @Override
    public Mono<PlatformRoleGrant> ensureFirstAdmin(UUID userId) {
        if (userId == null) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "No subject in the token"));
        }
        if (!isFirstAdminAccount(userId)) {
            return Mono.error(new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "The account is not in the first-administrator list"));
        }
        return repository.findActive(TNT_ADMIN, userId)
                .flatMap(active -> active.kind() == PlatformGrantKind.FIRST_ADMIN ? Mono.just(active)
                        // an ASSIGNED grant: superseded by the protected one
                        : recordFirstAdmin(userId, active))
                .switchIfEmpty(Mono.defer(() -> recordFirstAdmin(userId, null)))
                .doOnNext(g -> cache.confirmOwner(userId));
    }

    private Mono<PlatformRoleGrant> recordFirstAdmin(UUID userId, PlatformRoleGrant superseded) {
        Instant now = clock.instant();
        PlatformRoleGrant first = PlatformRoleGrant.newGrant(userId, PlatformGrantKind.FIRST_ADMIN, userId,
                platformTenantId, now);
        Mono<Boolean> retire = superseded == null ? Mono.just(true)
                : repository.revoke(superseded.id(), userId, SUPERSEDED_BY_FIRST_ADMIN, null, now);
        return retire
                .then(repository.insertIfNoActive(first))
                .as(transactions::transactional)
                .flatMap(saved -> changed(saved)
                        .then(alert(saved, true, IPlatformAdminAlertPort.Context.of(userId))).thenReturn(saved))
                // a concurrent first login recorded it already
                .switchIfEmpty(Mono.defer(() -> repository.findActive(TNT_ADMIN, userId)));
    }

    // ── administration ───────────────────────────────────────────────────

    @Override
    public Mono<PlatformRoleGrant> grant(Caller caller, UUID targetUserId) {
        return grant(caller, targetUserId, null);
    }

    @Override
    public Mono<PlatformRoleGrant> grant(Caller caller, UUID targetUserId, String targetEmail) {
        if (targetUserId == null) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "targetUserId is required"));
        }
        String email = normalizedEmail(targetEmail);
        if (email != null && !EMAIL.matcher(email).matches()) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "targetEmail is not a valid e-mail address"));
        }
        return requireAdmin(caller).then(Mono.defer(() -> {
            UUID source = caller.tenantId() != null ? caller.tenantId() : platformTenantId;
            return repository.findActive(TNT_ADMIN, targetUserId)
                    .switchIfEmpty(Mono.defer(() -> {
                        PlatformRoleGrant grant = PlatformRoleGrant.newGrant(targetUserId, PlatformGrantKind.ASSIGNED,
                                caller.userId(), source, clock.instant());
                        return repository.insertIfNoActive(grant)
                                .flatMap(saved -> changed(saved).then(alert(saved, true, new IPlatformAdminAlertPort.Context(caller.userId(), email))).thenReturn(saved))
                                .switchIfEmpty(Mono.defer(() -> repository.findActive(TNT_ADMIN, targetUserId)));
                    }));
        }));
    }

    @Override
    public Mono<PlatformRoleGrant> revoke(Caller caller, UUID grantId, String reason) {
        return requireAdmin(caller).then(find(grantId)).flatMap(grant -> {
            if (!grant.active()) {
                return Mono.just(grant);
            }
            if (grant.isProtected(firstAdminUserIds)) {
                return Mono.error(new ResponseStatusException(HttpStatus.CONFLICT,
                        "The TNT_ADMIN of a first administrator cannot be revoked"));
            }
            Instant now = clock.instant();
            return repository.revoke(grant.id(), caller.userId(), blankToNull(reason), null, now)
                    .flatMap(done -> repository.findById(grant.id()))
                    .flatMap(revoked -> changed(revoked).then(alert(revoked, false, IPlatformAdminAlertPort.Context.of(caller.userId()))).thenReturn(revoked));
        });
    }

    @Override
    public Mono<PlatformRoleGrant> find(UUID grantId) {
        return repository.findById(grantId).filter(g -> TNT_ADMIN.equals(g.roleCode()))
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Platform admin grant not found: " + grantId)));
    }

    @Override
    public Flux<PlatformRoleGrant> list(boolean includeRevoked) {
        return repository.findAll(TNT_ADMIN, includeRevoked);
    }

    // ── rules ────────────────────────────────────────────────────────────

    private Mono<Void> requireAdmin(Caller caller) {
        if (caller == null || caller.userId() == null) {
            return Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required"));
        }
        if (caller.firstAdmin()) {
            return Mono.empty();
        }
        return isPlatformAdmin(caller.userId()).flatMap(admin -> admin ? Mono.<Void>empty()
                : Mono.error(new ResponseStatusException(HttpStatus.FORBIDDEN, "TNT_ADMIN required")));
    }

    private Mono<Void> changed(PlatformRoleGrant grant) {
        cache.invalidate(grant.userId());
        try {
            changeNotifier.notifyChanged(platformTenantId, grant.userId());
        } catch (RuntimeException e) {
            log.warn("Platform admin change of {} not broadcast: {}", grant.userId(), e.getMessage());
        }
        return Mono.empty();
    }

    /** Deliberately loose: the Kernel provider is the judge of deliverability, this only refuses obvious typos. */
    private static final java.util.regex.Pattern EMAIL = java.util.regex.Pattern.compile("^[^@\\s]{1,64}@[^@\\s]+\\.[^@\\s]+$");

    private static String normalizedEmail(String email) {
        return email == null || email.isBlank() ? null : email.trim();
    }

    private Mono<Void> alert(PlatformRoleGrant grant, boolean granted, IPlatformAdminAlertPort.Context context) {
        if (alerts.isEmpty()) {
            return Mono.empty();
        }
        return Flux.fromIterable(alerts)
                .concatMap(a -> (granted ? a.granted(grant, firstAdminUserIds, context) : a.revoked(grant, firstAdminUserIds, context))
                        .onErrorResume(e -> {
                            log.warn("Platform admin alert {} for grant {} failed: {}",
                                    a.getClass().getSimpleName(), grant.id(), e.getMessage());
                            return Mono.empty();
                        }))
                .then()
                .onErrorResume(e -> Mono.empty());
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
