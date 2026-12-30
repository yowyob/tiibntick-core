package com.yowyob.tiibntick.core.notify.application.service.engine;

import java.util.Set;

/**
 * What the administrator can tune about the automatic sending system (D-273 defaults): global and per-channel
 * switches, quiet hours, hourly cap and burst grouping, de-duplication, retries and the failure alarm.
 */
public record NotifySettings(boolean enabled, Set<String> channelsOff, boolean quietEnabled, int quietStartHour,
                             int quietEndHour, String zone, int hourlyCap, int burstThreshold, int burstWindowSeconds,
                             int dedupeSeconds, int maxAttempts, int backoffSeconds, int failureAlertPercent,
                             int failureAlertMinVolume) {

    public static NotifySettings defaults() {
        return new NotifySettings(true, Set.of(), true, 22, 6, "Africa/Douala", 20, 3, 300, 30, 6, 30, 30, 10);
    }
}
