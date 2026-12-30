package com.yowyob.tiibntick.core.auth.domain.model;

import java.time.Duration;

/**
 * The limits on wrong handover codes (D-269): after {@code maxAttempts} wrong codes in a row the step is blocked for
 * {@code blockMinutes}; at {@code alertThreshold} wrong codes in all, an administrator is told. Defaults: 5, 15, 10.
 */
public record HandoverCodeRules(int maxAttempts, int blockMinutes, int alertThreshold) {

    public static final int DEFAULT_MAX_ATTEMPTS = 5;
    public static final int DEFAULT_BLOCK_MINUTES = 15;
    public static final int DEFAULT_ALERT_THRESHOLD = 10;

    public static HandoverCodeRules defaults() {
        return new HandoverCodeRules(DEFAULT_MAX_ATTEMPTS, DEFAULT_BLOCK_MINUTES, DEFAULT_ALERT_THRESHOLD);
    }

    public Duration blockDuration() {
        return Duration.ofMinutes(blockMinutes);
    }
}
