package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response;

import java.util.List;
import java.util.UUID;

/**
 * A relay point manager for admin listing (GET /api/v1/gofp/relay-managers).
 *
 * <p>{@code nationalId}/{@code nui} are left {@code null} — they live on
 * {@code GofpUser} (via {@code GofpFreelancer.coreUserId}), a further join
 * this endpoint doesn't make; add it if the admin UI needs those fields.
 */
public record RelayManagerResponse(
        UUID id,
        String firstName,
        String lastName,
        String phone,
        String email,
        String nationalId,
        String nui,
        List<UUID> managedRelayPointIds) {
}
