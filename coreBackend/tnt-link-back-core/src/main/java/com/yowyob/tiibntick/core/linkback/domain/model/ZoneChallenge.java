package com.yowyob.tiibntick.core.linkback.domain.model;

import com.yowyob.tiibntick.core.linkback.domain.exception.ChallengeException;
import lombok.Builder;
import lombok.Getter;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * A geographic challenge: deliver {@code target} parcels, verified in place, in a DAO zone between two dates, and win
 * points. Progress is never stored: it is counted from the verified deliveries of the zone, so it cannot drift.
 */
@Getter
@Builder(toBuilder = true)
public class ZoneChallenge {

    public static final int MAX_TARGET = 10_000;
    public static final int MAX_REWARD_POINTS = 1_000;
    public static final Duration MAX_DURATION = Duration.ofDays(366);

    private final UUID id;
    private final UUID tenantId;
    private final UUID zoneId;
    private final String title;
    private final String description;
    private final int target;
    private final int rewardPoints;
    private final Instant startsAt;
    private final Instant endsAt;
    private boolean cancelled;
    private final UUID createdBy;
    private final Instant createdAt;

    public static ZoneChallenge create(UUID tenantId, UUID zoneId, String title, String description, int target,
                                       int rewardPoints, Instant startsAt, Instant endsAt, UUID createdBy, Instant now) {
        if (title == null || title.isBlank() || title.length() > 200) {
            throw new ChallengeException("A challenge needs a title of at most 200 characters");
        }
        if (target < 1 || target > MAX_TARGET) {
            throw new ChallengeException("The target must be between 1 and " + MAX_TARGET + " deliveries");
        }
        if (rewardPoints < 0 || rewardPoints > MAX_REWARD_POINTS) {
            throw new ChallengeException("The reward must be between 0 and " + MAX_REWARD_POINTS + " points");
        }
        if (startsAt == null || endsAt == null || !endsAt.isAfter(startsAt)) {
            throw new ChallengeException("A challenge must end after it starts");
        }
        if (Duration.between(startsAt, endsAt).compareTo(MAX_DURATION) > 0) {
            throw new ChallengeException("A challenge lasts one year at most");
        }
        if (!endsAt.isAfter(now)) {
            throw new ChallengeException("A challenge cannot end in the past");
        }
        return ZoneChallenge.builder().id(UUID.randomUUID()).tenantId(tenantId).zoneId(zoneId).title(title.strip())
                .description(description == null || description.isBlank() ? null : description.strip())
                .target(target).rewardPoints(rewardPoints).startsAt(startsAt).endsAt(endsAt).createdBy(createdBy)
                .createdAt(now).build();
    }

    public boolean isActiveAt(Instant now) {
        return !cancelled && !now.isBefore(startsAt) && now.isBefore(endsAt);
    }

    public void cancel() {
        this.cancelled = true;
    }
}
