package com.yowyob.tiibntick.core.actor.domain.model;

import com.yowyob.tiibntick.core.auth.domain.model.AccountStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * One person of the platform, keyed by the Kernel account id ({@code user_id} = JWT {@code sub}). It holds what belongs
 * to the person and not to one of their profiles (D-257): presence, the link to the Kernel actor id, standing and
 * identity verification. No name, e-mail, phone or photo: those stay in the Kernel.
 */
public record TntUser(
        UUID userId,
        Instant firstSeenAt,
        UUID firstSeenTenantId,
        String firstSeenPlatform,
        Instant lastSeenAt,
        UUID kernelActorId,
        AccountStatus status,
        String statusReason,
        Instant statusSince,
        Instant statusUntil,
        UUID statusDecidedBy,
        String identityKycStatus,
        Instant identityVerifiedAt,
        UUID identityReviewedBy,
        String identityRejection,
        String termsVersion,
        Instant termsAcceptedAt,
        long version) {

    /**
     * The standing seen at {@code now}: a suspension whose end date has passed is already active, whether or not
     * the scheduled job has recorded the lifting yet.
     */
    public AccountStatus effectiveStatus(Instant now) {
        if (status == AccountStatus.SUSPENDED && statusUntil != null && !statusUntil.isAfter(now)) {
            return AccountStatus.ACTIVE;
        }
        return status;
    }

    public boolean identityVerified() {
        return "VERIFIED".equals(identityKycStatus);
    }
}
