package com.yowyob.tiibntick.core.actor.domain.exception;

/** A refused change of a person's standing; {@link Kind} decides the HTTP answer. */
public class AccountStandingException extends RuntimeException {

    public enum Kind { NOT_FOUND, INVALID, CONFLICT }

    private final Kind kind;

    public AccountStandingException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
