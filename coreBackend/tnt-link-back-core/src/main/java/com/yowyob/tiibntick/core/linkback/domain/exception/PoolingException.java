package com.yowyob.tiibntick.core.linkback.domain.exception;

/** A pooling step that cannot be taken now (wrong state, expired, parcel not where it should be): answered with 409. */
public class PoolingException extends RuntimeException {

    public PoolingException(String message) {
        super(message);
    }
}
