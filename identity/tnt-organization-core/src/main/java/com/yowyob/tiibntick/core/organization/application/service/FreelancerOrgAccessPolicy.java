package com.yowyob.tiibntick.core.organization.application.service;

import com.yowyob.tiibntick.core.auth.application.port.in.ResolveCurrentUserUseCase;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.roles.application.service.TntPermissionEvaluator;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Ownership rule of the freelancer micro-organisations.
 *
 * <p>The permissions {@code freelancer-org:owner} and {@code freelancer-org:join} only say that the caller
 * <em>may</em> act as an organisation owner or as an invited deliverer. They do not say <em>which</em>
 * organisation: the owner and the invited deliverer come from the request (path or body), so without this
 * rule any freelancer could act on the organisation of another one.
 *
 * <p>The caller must therefore be the actor named by the request. The platform administrator
 * ({@code freelancer-org-admin:manage}) acts on behalf of anybody.
 *
 * <p>The caller is recognised by its actor id, or by its Kernel user id: the actor of the Core is the Kernel
 * user ({@code sub}) while the token may also carry a separate {@code actor} claim.
 */
public class FreelancerOrgAccessPolicy {

    private final ResolveCurrentUserUseCase currentUser;
    private final TntPermissionEvaluator permissions;

    public FreelancerOrgAccessPolicy(ResolveCurrentUserUseCase currentUser, TntPermissionEvaluator permissions) {
        this.currentUser = currentUser;
        this.permissions = permissions;
    }

    /**
     * Succeeds when the caller is {@code expectedActorId} or the platform administrator; fails with 403 otherwise.
     *
     * @param expectedActorId the owner of the organisation, or the invited deliverer
     */
    public Mono<Void> requireActor(UUID expectedActorId) {
        return permissions.canFromCurrentContext("freelancer-org-admin", "manage")
                .defaultIfEmpty(false)
                .flatMap(admin -> admin ? Mono.<Void>empty() : requireSame(expectedActorId));
    }

    private Mono<Void> requireSame(UUID expectedActorId) {
        return currentUser.resolveCurrentContext()
                .flatMap(ctx -> isSame(ctx, expectedActorId)
                        ? Mono.<Void>empty()
                        : Mono.<Void>error(new ResponseStatusException(HttpStatus.FORBIDDEN,
                                "Only the owner of the organisation, or the invited deliverer, may do this")));
    }

    private static boolean isSame(TntSecurityContext ctx, UUID expectedActorId) {
        return expectedActorId != null
                && (expectedActorId.equals(ctx.actorId()) || expectedActorId.equals(ctx.userId()));
    }
}
