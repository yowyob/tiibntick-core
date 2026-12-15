package com.yowyob.tiibntick.core.marketback.adapter.in.web;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Common rules of the administrator routes of the marketplace: which tenant is acted on, the mandatory reason of a
 * state change, and the entry written to the immutable administrator journal (previous and new status). A failing
 * journal never fails the action.
 */
abstract class AdminMarketSupport {

    private IAdminActionRecorder journal;

    @Autowired(required = false)
    public void setJournal(IAdminActionRecorder journal) {
        this.journal = journal;
    }

    /** The tenant of the administrator's session, or the explicit one (a narrow, audited cross-tenant action). */
    static String tenantOf(UUID requested, TntUserIdentity admin) {
        return (requested != null ? requested : admin.tenantId()).toString();
    }

    static Mono<Void> requireReason(String reason) {
        return reason == null || reason.isBlank()
                ? Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "A reason is required"))
                : Mono.empty();
    }

    /**
     * Reads the object (404/refusal before anything changes), runs the change, journals it.
     *
     * @param reason {@code null} for an action that needs none
     */
    <R> Mono<R> change(TntUserIdentity admin, String action, String type, UUID id, String tenant, String reason,
                       Mono<R> read, Function<R, Object> status, Supplier<Mono<R>> act) {
        return read.flatMap(before -> act.get()
                .flatMap(after -> record(admin, action, type, id, tenant, reason == null ? null : reason.trim(),
                        status.apply(before), status.apply(after)).thenReturn(after)));
    }

    Mono<Void> record(TntUserIdentity admin, String action, String type, UUID id, String tenant, String reason,
                      Object previous, Object now) {
        if (journal == null) {
            return Mono.empty();
        }
        Map<String, Object> details = new HashMap<>();
        details.put("previousStatus", String.valueOf(previous));
        details.put("newStatus", String.valueOf(now));
        return journal.record(new IAdminActionRecorder.AdminAction(admin.userId(), action, type, id.toString(),
                UUID.fromString(tenant), reason, details)).onErrorResume(e -> Mono.empty());
    }
}
