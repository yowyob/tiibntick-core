package com.yowyob.tiibntick.core.agency.org.application.port;

import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Resolves the staff member behind {@code agency_branches.manager_id}. Implemented by the staff module,
 * which depends on this one; absent when the staff module is not deployed.
 */
public interface BranchManagerDirectory {

    /** Empty when the member no longer exists. */
    Mono<ManagerSummary> find(UUID tenantId, UUID staffMemberId);

    record ManagerSummary(UUID id, String fullName, String email, String phone, String role) {}
}
