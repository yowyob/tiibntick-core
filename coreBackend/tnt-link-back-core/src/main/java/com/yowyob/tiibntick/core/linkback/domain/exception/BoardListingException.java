package com.yowyob.tiibntick.core.linkback.domain.exception;

/** A board entry cannot do that now (closed, expired, your own, already taken): answered with 409. */
public class BoardListingException extends RuntimeException {

    public BoardListingException(String message) {
        super(message);
    }
}
