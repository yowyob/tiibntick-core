package com.yowyob.tiibntick.core.auth.domain.model;

/**
 * Standing of a person on the platform (D-257, D-262). It belongs to the person, not to one of its profiles.
 * {@code RESTRICTED} keeps read access; {@code SUSPENDED} is temporary; {@code BANNED} is final until an
 * administrator lifts it with a reason.
 */
public enum AccountStatus {
    ACTIVE, RESTRICTED, SUSPENDED, BANNED;

    /** Whether the person may write (create, transact). Only an active person may. */
    public boolean mayWrite() {
        return this == ACTIVE;
    }

    /** Whether the person may still read (everything but a ban or a suspension). */
    public boolean mayRead() {
        return this == ACTIVE || this == RESTRICTED;
    }

    public static AccountStatus parse(String value) {
        if (value == null) {
            return ACTIVE;
        }
        try {
            return valueOf(value.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return ACTIVE;
        }
    }
}
