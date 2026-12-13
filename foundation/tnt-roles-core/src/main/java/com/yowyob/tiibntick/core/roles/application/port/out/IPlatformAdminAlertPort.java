package com.yowyob.tiibntick.core.roles.application.port.out;

import com.yowyob.tiibntick.core.roles.domain.model.PlatformRoleGrant;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Outbound port — tells the world that a platform administrator was granted or revoked (decision D-172): audit
 * event, e-mail to the beneficiary and to the system-tenant owner. Every implementation is best-effort: an alert
 * that fails never undoes the grant or the revocation, the registry row being the durable record.
 *
 * @author MANFOUO Braun
 */
public interface IPlatformAdminAlertPort {

    /**
     * What the Core knows about the people to alert, beyond their account id. The Core keeps no e-mail address and the
     * Kernel refuses an e-mail without one ("Email delivery requires a recipientAddress", proved on kernel-core-dev
     * 2026-12-12), so an address is only ever available from the request itself.
     *
     * @param callerUserId     the account that made the request; its bearer lets the alert read that account's own
     *                         address from the Kernel. May be null (no request behind the event).
     * @param beneficiaryEmail address typed by the administrator who grants the role; used for this alert only, never
     *                         stored. May be null.
     */
    record Context(UUID callerUserId, String beneficiaryEmail) {
        public static Context none() {
            return new Context(null, null);
        }

        public static Context of(UUID callerUserId) {
            return new Context(callerUserId, null);
        }
    }

    /** {@code systemOwnerUserId} may be null when the system-tenant owner has not logged in yet. */
    Mono<Void> granted(PlatformRoleGrant grant, UUID systemOwnerUserId);

    Mono<Void> revoked(PlatformRoleGrant grant, UUID systemOwnerUserId);

    /** Same as {@link #granted(PlatformRoleGrant, UUID)}, with what the request tells about the recipients. */
    default Mono<Void> granted(PlatformRoleGrant grant, UUID systemOwnerUserId, Context context) {
        return granted(grant, systemOwnerUserId);
    }

    /** Same as {@link #revoked(PlatformRoleGrant, UUID)}, with what the request tells about the recipients. */
    default Mono<Void> revoked(PlatformRoleGrant grant, UUID systemOwnerUserId, Context context) {
        return revoked(grant, systemOwnerUserId);
    }
}
