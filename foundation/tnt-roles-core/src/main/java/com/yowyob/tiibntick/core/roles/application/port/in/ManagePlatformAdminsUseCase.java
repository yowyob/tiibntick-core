package com.yowyob.tiibntick.core.roles.application.port.in;

import com.yowyob.tiibntick.core.roles.domain.model.PlatformRoleGrant;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * Inbound port — the TiiBnTick platform administrators (TNT_ADMIN), held by the Core registry whatever the tenant
 * of the login (decisions D-159 to D-175, {@code docs/architecture/chantiers/registre-administrateurs-plateforme.md}).
 *
 * @author MANFOUO Braun
 */
public interface ManagePlatformAdminsUseCase {

    /**
     * Who acts: the token subject, the token's tenant ({@code tid}, audit only) and whether the account is in the
     * deployment allow-list of first administrators.
     */
    record Caller(UUID userId, UUID tenantId, boolean firstAdmin) {}

    /** Whether the account holds an active TNT_ADMIN grant (cached, D-168). */
    Mono<Boolean> isPlatformAdmin(UUID userId);

    /** D-215: whether the account is in the deployment allow-list of first administrators. */
    boolean isFirstAdminAccount(UUID userId);

    /** D-215: the deployment allow-list of first administrators. */
    java.util.Set<UUID> firstAdminUserIds();

    /**
     * D-215: records (once) the protected FIRST_ADMIN grant of an account of the allow-list, at its first login.
     * Fails with 403 for an account that is not in the list.
     */
    Mono<PlatformRoleGrant> ensureFirstAdmin(UUID userId);

    /** D-166: any active TNT_ADMIN; idempotent when the account already holds the role. */
    Mono<PlatformRoleGrant> grant(Caller caller, UUID targetUserId);

    /**
     * Same as {@link #grant(Caller, UUID)}; {@code targetEmail} is the address the granting administrator typed for the
     * beneficiary. It only lets the alert e-mail reach that person (the Core keeps no address and the Kernel cannot
     * find one from an account id): it is never stored. Null or blank means "no address known".
     */
    Mono<PlatformRoleGrant> grant(Caller caller, UUID targetUserId, String targetEmail);

    /** D-215, D-166: revokes an ASSIGNED grant; the protected first-administrator grant answers 409. */
    Mono<PlatformRoleGrant> revoke(Caller caller, UUID grantId, String reason);

    Mono<PlatformRoleGrant> find(UUID grantId);

    Flux<PlatformRoleGrant> list(boolean includeRevoked);
}
