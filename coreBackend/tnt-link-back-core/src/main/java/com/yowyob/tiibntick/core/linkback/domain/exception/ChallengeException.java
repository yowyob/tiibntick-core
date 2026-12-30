package com.yowyob.tiibntick.core.linkback.domain.exception;

/** A challenge request that cannot be accepted (answered with 400; "not found" with 404). */
public class ChallengeException extends RuntimeException {

    public ChallengeException(String message) {
        super(message);
    }
}
