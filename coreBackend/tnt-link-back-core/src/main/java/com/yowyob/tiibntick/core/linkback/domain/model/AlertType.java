package com.yowyob.tiibntick.core.linkback.domain.model;

/** Community-reported network alert categories for the Link product. */
public enum AlertType {
    POTHOLE,
    FLOODING,
    TRAFFIC_JAM,
    ROAD_CLOSURE,
    ACCIDENT,
    OTHER;

    /** How long a report stays true when nobody closes it: a jam passes in hours, a pothole stays for weeks. */
    public java.time.Duration defaultLifetime() {
        return switch (this) {
            case TRAFFIC_JAM -> java.time.Duration.ofHours(2);
            case ACCIDENT -> java.time.Duration.ofHours(4);
            case FLOODING -> java.time.Duration.ofHours(12);
            case ROAD_CLOSURE -> java.time.Duration.ofDays(3);
            case POTHOLE -> java.time.Duration.ofDays(30);
            case OTHER -> java.time.Duration.ofHours(24);
        };
    }
}
