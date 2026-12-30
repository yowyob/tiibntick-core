package com.yowyob.tiibntick.core.actor.adapter.in.web.dto;

import com.yowyob.tiibntick.core.actor.domain.model.ActorIdentitySummary;
import com.yowyob.tiibntick.core.actor.domain.model.FreelancerProfile;
import com.yowyob.tiibntick.core.actor.domain.model.ServiceZoneId;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * {@code identity} is resolved live from the Kernel via
 * {@code IResolveActorIdentityUseCase} — never persisted on the profile
 * itself, so it can be {@code null} if the Kernel is unreachable or does not
 * (yet) expose a by-id actor lookup.
 */
/**
 * {@code preferredLanguage} is the language of the ACCOUNT: identical on every profile of the same person,
 * changed through {@code PUT /api/v1/me/language}, never per profile.
 */
public record FreelancerProfileResponse(
        UUID id,
        UUID tenantId,
        UUID actorId,
        String actorStatus,
        String kycStatus,
        Double locationLat,
        Double locationLng,
        double ratingScore,
        int ratingTotal,
        List<UUID> serviceZoneIds,
        List<AvailabilitySlotDto> availabilitySlots,
        Set<UUID> associatedAgencyIds,
        Instant createdAt,
        Instant updatedAt,
        String preferredLanguage,
        UUID photoId,
        ActorIdentitySummary identity) {

    public static FreelancerProfileResponse from(FreelancerProfile p) {
        return from(p, null);
    }

    public static FreelancerProfileResponse from(FreelancerProfile p, ActorIdentitySummary identity) {
        return new FreelancerProfileResponse(
                p.id(), p.tenantId(), p.actorId(),
                p.actorStatus().name(), p.kycStatus().name(),
                p.hasLocation() ? p.currentLocation().latitude() : null,
                p.hasLocation() ? p.currentLocation().longitude() : null,
                p.rating().score(), p.rating().totalRatings(),
                p.serviceZoneIds().stream().map(ServiceZoneId::value).toList(),
                p.availabilitySlots().stream().map(AvailabilitySlotDto::from).toList(),
                p.associatedAgencyIds(),
                p.createdAt(), p.updatedAt(), p.preferredLanguage(), photoOf(p, identity), identity);
    }

    /**
     * What a third party may see (audit 2026-12-25, IDF-013): the position rounded to about a kilometre, no phone,
     * no e-mail. The person themselves and the staff keep the full response.
     */
    public FreelancerProfileResponse publicView() {
        ActorIdentitySummary masked = identity == null ? null : new ActorIdentitySummary(
                identity.actorId(), identity.displayName(), null, null,
                identity.firstName(), identity.lastName(), identity.photoId());
        return new FreelancerProfileResponse(id, tenantId, actorId, actorStatus, kycStatus,
                coarse(locationLat), coarse(locationLng), ratingScore, ratingTotal, serviceZoneIds,
                availabilitySlots, associatedAgencyIds, createdAt, updatedAt, preferredLanguage, photoId, masked);
    }

    private static Double coarse(Double v) {
        return v == null ? null : Math.round(v * 100.0) / 100.0;
    }

    /** The photo comes from the Kernel (account avatar); it is put on the profile so every platform reads it there. */
    private static UUID photoOf(com.yowyob.tiibntick.core.actor.domain.model.TntActorProfile p, ActorIdentitySummary identity) {
        if (identity != null && identity.photoId() != null) {
            p.attachPhotoId(identity.photoId());
        }
        return p.photoId();
    }
}
