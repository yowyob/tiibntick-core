package com.yowyob.tiibntick.core.roles.application.service;

import com.yowyob.tiibntick.core.roles.application.port.in.ManagePlatformAdminsUseCase;
import com.yowyob.tiibntick.core.roles.application.port.in.ManagePlatformAdminsUseCase.Caller;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Reads the acting {@link Caller} from the reactive security context populated by the JWT converter: the subject
 * (Kernel user id) and the synthetic {@code TENANT_<tid>} authority (audit only). Whether the account is a first
 * administrator is decided by the deployment allow-list, never by anything the token says.
 *
 * @author MANFOUO Braun
 */
public final class PlatformAdminCallers {

    private PlatformAdminCallers() {
    }

    public static Mono<Caller> current(ManagePlatformAdminsUseCase admins) {
        return ReactiveSecurityContextHolder.getContext()
                .map(SecurityContext::getAuthentication)
                .filter(Authentication::isAuthenticated)
                .map(auth -> of(auth, admins));
    }

    public static Caller of(Authentication auth, ManagePlatformAdminsUseCase admins) {
        UUID tenant = null;
        for (GrantedAuthority a : auth.getAuthorities()) {
            String s = a.getAuthority();
            if (s != null && tenant == null && s.startsWith("TENANT_")) {
                tenant = uuid(s.substring("TENANT_".length()));
            }
        }
        UUID user = uuid(auth.getName());
        return new Caller(user, tenant, user != null && admins != null && admins.isFirstAdminAccount(user));
    }

    private static UUID uuid(String s) {
        try {
            return s == null ? null : UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
