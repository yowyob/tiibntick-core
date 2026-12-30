package com.yowyob.tiibntick.core.gofreelancer.domain.exception;

import org.springframework.http.HttpStatus;

/**
 * Too many wrong codes on one step of a delivery (D-269): the step is blocked for a while, even for the right code.
 * Answered 429 with the stable code {@value #CODE}.
 */
public class HandoverCodeBlockedException extends CodedStatusException {

    public static final String CODE = "HANDOVER_CODE_BLOCKED";

    private final long retryAfterSeconds;

    public HandoverCodeBlockedException(long retryAfterSeconds) {
        super(HttpStatus.TOO_MANY_REQUESTS, CODE,
                "Trop de codes incorrects : cette étape est bloquée, réessayez dans "
                        + Math.max(1, (retryAfterSeconds + 59) / 60) + " minute(s).");
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
