package com.yowyob.tiibntick.core.linkback.adapter.in.web.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public record CreateChallengeRequest(@NotNull UUID zoneId, @NotBlank @Size(max = 200) String title,
                                     @Size(max = 2000) String description, int target, int rewardPoints,
                                     @NotNull Instant startsAt, @NotNull Instant endsAt) {
}
