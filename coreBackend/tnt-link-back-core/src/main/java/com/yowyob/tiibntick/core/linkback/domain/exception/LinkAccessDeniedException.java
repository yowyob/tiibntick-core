package com.yowyob.tiibntick.core.linkback.domain.exception;

/** The caller is known but not allowed to do this on this object: answered with 403. */
public class LinkAccessDeniedException extends RuntimeException {

    public LinkAccessDeniedException(String message) {
        super(message);
    }
}
