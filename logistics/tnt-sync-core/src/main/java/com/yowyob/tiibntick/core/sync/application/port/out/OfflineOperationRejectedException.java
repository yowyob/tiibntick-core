package com.yowyob.tiibntick.core.sync.application.port.out;

/**
 * Thrown by an {@link IOfflineOperationApplier} when the business module REFUSES an operation on purpose (the person lacks
 * a permission, or the resource belongs to someone else) as opposed to failing by accident.
 *
 * <p>The push still succeeds as a whole; the operation is marked failed and reported to the device in
 * {@code SyncPushResponse.rejected}, with this {@code code} and {@code reason}, so the client can undo its optimistic change
 * and tell the person why. Without this signal a refused operation looked like an applied one (D-233).
 */
public class OfflineOperationRejectedException extends RuntimeException {

    private final String code;

    public OfflineOperationRejectedException(String code, String reason) {
        super(reason);
        this.code = code;
    }

    public OfflineOperationRejectedException(String code, String reason, Throwable cause) {
        super(reason, cause);
        this.code = code;
    }

    /** Stable machine code of the refusal, e.g. {@code ROLE_FORBIDDEN}. */
    public String code() {
        return code;
    }

    /** Readable explanation of the refusal. */
    public String reason() {
        return getMessage();
    }
}
