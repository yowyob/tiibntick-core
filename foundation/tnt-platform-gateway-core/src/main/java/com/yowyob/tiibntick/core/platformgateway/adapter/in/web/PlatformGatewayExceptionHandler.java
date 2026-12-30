package com.yowyob.tiibntick.core.platformgateway.adapter.in.web;

import com.yowyob.tiibntick.core.platformgateway.domain.exception.TntPlatformGatewayException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Turns the gateway's domain refusals into the HTTP answer they deserve: a missing client or key is a 404, a state that
 * forbids the change (revoked key, decommissioned client) a 409, a missing scope a 403, anything else a 400.
 * Without it every refusal surfaced as a server error.
 */
@RestControllerAdvice
public class PlatformGatewayExceptionHandler {

    @ExceptionHandler(TntPlatformGatewayException.class)
    public ProblemDetail handle(TntPlatformGatewayException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(statusOf(ex.getCode()), ex.getMessage());
        pd.setProperty("code", ex.getCode());
        return pd;
    }

    static HttpStatus statusOf(String code) {
        if (code == null) return HttpStatus.BAD_REQUEST;
        return switch (code) {
            case "PLATFORM_CLIENT_NOT_FOUND", "API_KEY_NOT_FOUND", "SSO_CONTEXT_NOT_FOUND" -> HttpStatus.NOT_FOUND;
            case "PLATFORM_INVALID_STATE" -> HttpStatus.CONFLICT;
            case "PLATFORM_UNAUTHORIZED" -> HttpStatus.UNAUTHORIZED;
            case "PLATFORM_SCOPE_FORBIDDEN" -> HttpStatus.FORBIDDEN;
            case "SSO_TOKEN_EXCHANGE_FAILED" -> HttpStatus.BAD_GATEWAY;
            default -> HttpStatus.BAD_REQUEST;
        };
    }
}
