package com.yowyob.tiibntick.core.linkback.domain.model;

public enum AlertStatus {
    ACTIVE,
    RESOLVED,
    EXPIRED,
    /** Removed by an administrator (moderation); never shown again. */
    ARCHIVED
}
