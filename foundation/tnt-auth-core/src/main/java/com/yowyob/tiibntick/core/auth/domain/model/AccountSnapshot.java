package com.yowyob.tiibntick.core.auth.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * What the platform knows about a person at one instant (read model of {@code tnt_actor.tnt_user}).
 * {@code status} is the <b>effective</b> status: a suspension whose end date has passed is already {@code ACTIVE}.
 */
public record AccountSnapshot(
        UUID userId,
        AccountStatus status,
        String statusReason,
        Instant statusUntil,
        String identityKycStatus,
        UUID kernelActorId,
        Instant readAt) {

    /** Shown when no registry is installed (module tests) or when the person cannot be read: nothing is refused. */
    public static AccountSnapshot unrestricted(UUID userId) {
        return new AccountSnapshot(userId, AccountStatus.ACTIVE, null, null, "PENDING", null, Instant.now());
    }

    public boolean identityVerified() {
        return "VERIFIED".equals(identityKycStatus);
    }
}
