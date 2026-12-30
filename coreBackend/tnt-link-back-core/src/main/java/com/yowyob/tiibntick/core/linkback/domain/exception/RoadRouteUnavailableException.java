package com.yowyob.tiibntick.core.linkback.domain.exception;

/** The routing service gave no usable road between the two points: answered with 502, never with a guess. */
public class RoadRouteUnavailableException extends RuntimeException {

    public RoadRouteUnavailableException(String message) {
        super(message);
    }

    public RoadRouteUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
