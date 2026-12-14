package com.yowyob.tiibntick.common.audit;

import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;

/**
 * Records an action of a platform administrator (TNT_ADMIN) in the immutable journal (admin spec, section 4 bis).
 * Owned by the lowest layer so that every module that offers an administrator action can record it without
 * depending on the module that stores the journal. Optional for callers: without an implementation nothing is
 * recorded. Recording never fails the caller: a failure is logged loudly.
 */
public interface IAdminActionRecorder {

    /**
     * @param actorUserId    the administrator
     * @param action         a stable code such as {@code DELIVERY_CANCEL}, {@code ESCROW_REFUND}
     * @param objectType     what was acted on ({@code DELIVERY}, {@code ANNOUNCEMENT}, {@code ESCROW}, ...)
     * @param objectId       its identifier
     * @param objectTenantId the tenant the object belongs to, may be {@code null}
     * @param reason         why (mandatory for an action that changes a state), may be {@code null} for a read
     * @param details        small extra facts (previous state, counts), may be {@code null}
     */
    record AdminAction(UUID actorUserId, String action, String objectType, String objectId, UUID objectTenantId,
                       String reason, Map<String, Object> details) {
    }

    Mono<Void> record(AdminAction action);
}
