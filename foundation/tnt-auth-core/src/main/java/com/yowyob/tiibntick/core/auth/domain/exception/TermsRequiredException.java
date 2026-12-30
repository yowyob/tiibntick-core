package com.yowyob.tiibntick.core.auth.domain.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * 403 with the machine-readable code {@code TERMS_REQUIRED}: the person has not accepted the version of the terms of
 * use that the platform now requires (D-377). {@code termsVersion} is the version to accept
 * ({@code POST /api/v1/users/me/terms}).
 */
public class TermsRequiredException extends ResponseStatusException {

    private final String termsVersion;

    public TermsRequiredException(String termsVersion) {
        super(HttpStatus.FORBIDDEN, "TERMS_REQUIRED: the terms of use version " + termsVersion + " must be accepted");
        this.termsVersion = termsVersion;
        getBody().setProperty("code", "TERMS_REQUIRED");
        getBody().setProperty("termsVersion", termsVersion);
    }

    public String termsVersion() {
        return termsVersion;
    }
}
