package com.yowyob.tiibntick.core.linkback.adapter.in.web.response;

import com.yowyob.tiibntick.core.linkback.domain.model.ZoneChallenge;

import java.time.Instant;
import java.util.UUID;

public record ChallengeResponse(UUID id, UUID zoneId, String title, String description, int target, int rewardPoints,
                                Instant startsAt, Instant endsAt, boolean cancelled, boolean active) {

    public static ChallengeResponse of(ZoneChallenge c) {
        return new ChallengeResponse(c.getId(), c.getZoneId(), c.getTitle(), c.getDescription(), c.getTarget(),
                c.getRewardPoints(), c.getStartsAt(), c.getEndsAt(), c.isCancelled(), c.isActiveAt(Instant.now()));
    }
}
