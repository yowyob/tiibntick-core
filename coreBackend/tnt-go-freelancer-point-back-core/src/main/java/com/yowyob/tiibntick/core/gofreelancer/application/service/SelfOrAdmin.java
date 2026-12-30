package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import org.springframework.security.access.AccessDeniedException;
import reactor.core.publisher.Mono;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Object-level rule of the older Go routes (audit 2026-12-25, family F1): a caller reaches the data of an account
 * only when the account is his own, or when his permissions say so ({@code gofp-admin:manage}, never a role code).
 * The id compared is always the one read from the token, never one taken from a body or a header.
 */
public final class SelfOrAdmin {

    private SelfOrAdmin() {
    }

    /** The caller holds the platform administration permission of the Go module. */
    public static boolean isAdmin(TntSecurityContext ctx) {
        return ctx != null && ctx.hasPermission("gofp-admin", "manage");
    }

    /** The caller's own account id (from the token), or empty. */
    public static UUID callerId(TntSecurityContext ctx) {
        return ctx == null ? null : ctx.userId();
    }

    public static boolean isSelf(UUID accountId, TntSecurityContext ctx) {
        UUID caller = callerId(ctx);
        return caller != null && caller.equals(accountId);
    }

    /** Runs {@code action} when the account is the caller's or the caller is an administrator; 403 otherwise. */
    public static <T> Mono<T> run(UUID accountId, TntSecurityContext ctx, Supplier<Mono<T>> action) {
        if (callerId(ctx) == null) {
            return Mono.error(new AccessDeniedException("An authenticated user is required"));
        }
        if (isAdmin(ctx) || isSelf(accountId, ctx)) {
            return Mono.defer(action);
        }
        return Mono.error(new AccessDeniedException("This account belongs to someone else"));
    }
}
