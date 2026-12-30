package com.yowyob.tiibntick.core.gofreelancer.domain.exception;

import org.springframework.http.HttpStatus;

/**
 * D-190 — the refusals of {@code PATCH /api/relay-deposits/{id}/retrieve}, each with its HTTP status and a stable
 * {@code code} in the error body (answered by {@code GlobalExceptionHandler} like every {@link CodedStatusException}):
 * <ul>
 *   <li>{@value #PICKUP_CODE_INVALID} — 422, the recipient's code is missing or wrong;</li>
 *   <li>{@value #RELAY_DEPOSIT_NOT_FOUND} / {@value #DELIVERY_NOT_FOUND} — 404;</li>
 *   <li>{@value #ALREADY_RETRIEVED} / {@value #DELIVERY_NOT_AT_RELAY} — 409, state incompatible with a retrieval;</li>
 *   <li>{@value #RELAY_RETRIEVAL_FAILED} — 500, internal failure, generic message (never shown as a wrong code).</li>
 * </ul>
 */
public class RelayRetrievalException extends CodedStatusException {

    public static final String PICKUP_CODE_INVALID = "PICKUP_CODE_INVALID";
    public static final String RELAY_DEPOSIT_NOT_FOUND = "RELAY_DEPOSIT_NOT_FOUND";
    public static final String DELIVERY_NOT_FOUND = "DELIVERY_NOT_FOUND";
    public static final String ALREADY_RETRIEVED = "ALREADY_RETRIEVED";
    public static final String DELIVERY_NOT_AT_RELAY = "DELIVERY_NOT_AT_RELAY";
    public static final String RELAY_RETRIEVAL_FAILED = "RELAY_RETRIEVAL_FAILED";
    /** 409 — the relay point is on the way, not the destination: the recipient's code is not accepted there (D-269). */
    public static final String NOT_DESTINATION_RELAY = "NOT_DESTINATION_RELAY";

    private RelayRetrievalException(HttpStatus status, String code, String reason, Throwable cause) {
        super(status, code, reason, cause);
    }

    /** 422 — the code is missing or does not match the delivery's code. */
    public static RelayRetrievalException invalidCode(String reason) {
        return new RelayRetrievalException(HttpStatus.UNPROCESSABLE_CONTENT, PICKUP_CODE_INVALID, reason, null);
    }

    /** 404 — the deposit or its delivery is unknown. */
    public static RelayRetrievalException notFound(String code, String reason, Throwable cause) {
        return new RelayRetrievalException(HttpStatus.NOT_FOUND, code, reason, cause);
    }

    /** 409 — already retrieved, or the delivery is not at the relay point. */
    public static RelayRetrievalException conflict(String code, String reason, Throwable cause) {
        return new RelayRetrievalException(HttpStatus.CONFLICT, code, reason, cause);
    }

    /** 500 — internal failure; the message stays generic. */
    public static RelayRetrievalException failed(Throwable cause) {
        return new RelayRetrievalException(HttpStatus.INTERNAL_SERVER_ERROR, RELAY_RETRIEVAL_FAILED,
                "Le retrait n'a pas pu être enregistré. Réessayez plus tard.", cause);
    }
}
