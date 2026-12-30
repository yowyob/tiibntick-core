package com.yowyob.tiibntick.core.auth.domain.exception;

import com.yowyob.tiibntick.core.auth.domain.model.IdentityScope;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** 403 with the machine-readable code {@code IDENTITY_REQUIRED}: the person must have their identity verified first. */
public class IdentityRequiredException extends ResponseStatusException {

    private final IdentityScope scope;

    public IdentityRequiredException(IdentityScope scope) {
        super(HttpStatus.FORBIDDEN, "IDENTITY_REQUIRED: a verified identity is needed for " + scope);
        this.scope = scope;
        getBody().setProperty("code", "IDENTITY_REQUIRED");
        getBody().setProperty("scope", scope.name());
    }

    public IdentityScope scope() {
        return scope;
    }
}
