package com.yowyob.tiibntick.core.marketback.application.security;

import com.yowyob.tiibntick.core.auth.application.port.in.ResolveCurrentUserUseCase;
import com.yowyob.tiibntick.core.roles.application.service.TntPermissionEvaluator;
import com.yowyob.tiibntick.core.roles.domain.exception.TntRoleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.List;

/**
 * Per-user permissions of the Market (decisions D-231, D-233).
 *
 * <p>The Market's platform routes are reached by the Market backend with its client key and the person's access token,
 * which it forwards ({@code ForwardedEndUserWebFilter}). That person is the caller here and the role permissions apply
 * to them. A call with no person (an internal process) is never refused here: what the backend may do is bounded by its
 * client scope. The mode, {@code tnt.market.permissions.mode}:
 * <ul>
 *   <li>{@code identified} (default, and the value of anything unrecognised: fail safe): refuses (403) an identified
 *       person who lacks the permission or does not own the resource;</li>
 *   <li>{@code log}: evaluates and only <b>logs</b> what would be refused. A transition aid, not a default.</li>
 * </ul>
 * Before refusing, a person who already is a Market user is enrolled in the role they lack ({@link MarketEnrollment}).
 */
@Component
public class MarketAccess {

    private static final Logger log = LoggerFactory.getLogger(MarketAccess.class);

    public enum Mode { LOG, IDENTIFIED }

    private final ResolveCurrentUserUseCase users;
    private final TntPermissionEvaluator evaluator;
    private final MarketEnrollment enrollment;
    private final Mode mode;

    public MarketAccess(ResolveCurrentUserUseCase users, TntPermissionEvaluator evaluator, MarketEnrollment enrollment,
                        @Value("${tnt.market.permissions.mode:identified}") String mode) {
        this.users = users;
        this.evaluator = evaluator;
        this.enrollment = enrollment;
        this.mode = "log".equalsIgnoreCase(mode == null ? "" : mode.trim()) ? Mode.LOG : Mode.IDENTIFIED;
    }

    public Mode mode() {
        return mode;
    }

    /** Completes when the current caller may; errors with {@link TntRoleException} (403) when refused in {@code identified} mode. */
    public Mono<Void> requireMarketPermission(String resource, String action) {
        return users.resolveCurrentContextOrAnonymous().flatMap(ctx -> {
            if (ctx.userId() == null) {
                return Mono.<Void>empty(); // no end user attached: the backend's own call
            }
            return evaluator.canFromCurrentContext(resource, action).flatMap(allowed -> {
                if (Boolean.TRUE.equals(allowed)) {
                    return Mono.<Void>empty();
                }
                return enrollment.enroll(resource, action, ctx).flatMap(enrolled -> Boolean.TRUE.equals(enrolled)
                        ? Mono.<Void>empty()
                        : refuse(ctx.userId().toString(), TntRoleException.forbidden(resource, action),
                                "permission " + resource + ":" + action));
            });
        });
    }

    /** Applies the mode to a refusal: logs it (mode {@code log}) or raises it (mode {@code identified}). */
    public Mono<Void> refuse(String user, TntRoleException refusal, String what) {
        if (mode == Mode.LOG) {
            log.warn("Market {} would be refused to user {} (mode log: allowed)", what, user);
            return Mono.empty();
        }
        return Mono.error(refusal);
    }

    /** Whether the caller is a platform administrator: they hold the commerce administration permission only they have. */
    public Mono<Boolean> isPlatformAdmin() {
        return evaluator.canFromCurrentContext("market-commerce-admin", "manage").onErrorReturn(false);
    }

    /**
     * The permissions, among {@code candidates} ({@code resource:action}), that the current caller holds right now or would
     * be given at first use through {@link MarketEnrollment} — what a screen needs to decide what to show. Enrollment is the
     * same one a first action would trigger, so asking changes nothing a first action would not. Empty when no end user is
     * attached to the call.
     */
    public Mono<List<String>> permissionsHeld(Collection<String> candidates) {
        return users.resolveCurrentContextOrAnonymous().flatMap(ctx -> {
            if (ctx.userId() == null) {
                return Mono.just(List.<String>of());
            }
            return Flux.fromIterable(candidates).concatMap(permission -> {
                String[] parts = permission.split(":", 2);
                return evaluator.canFromCurrentContext(parts[0], parts[1]).onErrorReturn(false)
                        .flatMap(allowed -> Boolean.TRUE.equals(allowed)
                                ? Mono.just(true)
                                : enrollment.enroll(parts[0], parts[1], ctx).onErrorReturn(false))
                        .filter(Boolean::booleanValue).map(ok -> permission);
            }).collectList();
        });
    }
}
