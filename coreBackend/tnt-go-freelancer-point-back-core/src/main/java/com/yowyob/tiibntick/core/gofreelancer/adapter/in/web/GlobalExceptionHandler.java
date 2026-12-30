package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.actor.domain.exception.DelivererNotFoundException;
import com.yowyob.tiibntick.core.delivery.domain.exception.AnnouncementNotFoundException;
import com.yowyob.tiibntick.core.delivery.domain.exception.DeliveryDomainException;
import com.yowyob.tiibntick.core.delivery.domain.exception.DeliveryNotFoundException;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.DuplicateResourceException;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.FreelancerNotFoundException;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.InvalidCredentialsException;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.InvalidTokenException;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.ResourceNotFoundException;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.ValidationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.codec.DecodingException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;

/**
 * Global exception handler for the Go Freelancer Point module.
 * Maps domain / security / decoding failures to the correct HTTP status
 * instead of collapsing everything into 500.
 *
 * @author MANFOUO BRAUN
 */
@Slf4j
@RestControllerAdvice(basePackages = "com.yowyob.tiibntick.core.gofreelancer")
public class GlobalExceptionHandler {

    @ExceptionHandler({
            ResourceNotFoundException.class,
            AnnouncementNotFoundException.class,
            DeliveryNotFoundException.class,
            DelivererNotFoundException.class,
            FreelancerNotFoundException.class
    })
    public Mono<ResponseEntity<ErrorResponse>> handleResourceNotFoundException(
            RuntimeException ex, ServerWebExchange exchange) {
        return error(HttpStatus.NOT_FOUND, "Not Found", ex.getMessage(), exchange);
    }

    @ExceptionHandler(InvalidTokenException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleInvalidToken(
            InvalidTokenException ex, ServerWebExchange exchange) {
        return error(HttpStatus.BAD_REQUEST, "Bad Request", ex.getMessage(), exchange);
    }

    @ExceptionHandler(WebClientResponseException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleWebClient(
            WebClientResponseException ex, ServerWebExchange exchange) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        if (status == null) {
            status = HttpStatus.BAD_GATEWAY;
        }
        return error(status, status.getReasonPhrase(), ex.getMessage(), exchange);
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleDuplicateResourceException(
            DuplicateResourceException ex, ServerWebExchange exchange) {
        return error(HttpStatus.CONFLICT, "Conflict", ex.getMessage(), exchange);
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleDuplicateKeyException(
            DuplicateKeyException ex, ServerWebExchange exchange) {
        log.warn("[DuplicateKey] constraint violation on {}: {}", exchange.getRequest().getPath().value(), ex.getMessage());
        String message = "A resource with this information already exists";
        if (ex.getMessage() != null) {
            if (ex.getMessage().contains("persons_email_key")) {
                message = "Email already exists";
            } else if (ex.getMessage().contains("persons_national_id_key")) {
                message = "National ID already exists";
            }
        }
        return error(HttpStatus.CONFLICT, "Conflict", message, exchange);
    }

    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleValidationException(
            WebExchangeBindException ex, ServerWebExchange exchange) {
        String message = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .reduce((a, b) -> a + ", " + b)
                .orElse("Validation error");
        return error(HttpStatus.BAD_REQUEST, "Bad Request", message, exchange);
    }

    @ExceptionHandler(ValidationException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleCustomValidationException(
            ValidationException ex, ServerWebExchange exchange) {
        return error(HttpStatus.BAD_REQUEST, "Bad Request", ex.getMessage(), exchange);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleInvalidCredentialsException(
            InvalidCredentialsException ex, ServerWebExchange exchange) {
        return error(HttpStatus.UNAUTHORIZED, "Unauthorized", ex.getMessage(), exchange);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleAccessDenied(
            AccessDeniedException ex, ServerWebExchange exchange) {
        return error(HttpStatus.FORBIDDEN, "Forbidden", ex.getMessage(), exchange);
    }

    @ExceptionHandler({ServerWebInputException.class, DecodingException.class})
    public Mono<ResponseEntity<ErrorResponse>> handleBadInput(
            Exception ex, ServerWebExchange exchange) {
        String message = ex.getMessage() != null ? ex.getMessage() : "Invalid request body";
        Throwable cause = ex.getCause();
        if (cause != null && cause.getMessage() != null) {
            message = cause.getMessage();
        }
        return error(HttpStatus.BAD_REQUEST, "Bad Request", message, exchange);
    }

    /** Lot C-53 — a refusal with a stable code in the body (e.g. {@code NO_COURIER_YET}). */
    @ExceptionHandler(com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleCoded(
            com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException ex,
            ServerWebExchange exchange) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        if (ex instanceof com.yowyob.tiibntick.core.gofreelancer.domain.exception.HandoverCodeBlockedException blocked) {
            // the apps count down from this instead of parsing the sentence (LA-1bis)
            long seconds = Math.max(1, blocked.getRetryAfterSeconds());
            return Mono.just(ResponseEntity.status(status).header("Retry-After", Long.toString(seconds))
                    .body(new ErrorResponse(LocalDateTime.now(), status.value(), status.getReasonPhrase(), ex.getReason(),
                            exchange.getRequest().getPath().value(), ex.getCode(), null, seconds)));
        }
        return error(status, status.getReasonPhrase(), ex.getReason(), ex.getCode(), exchange);
    }

    /** Lot C-53 — wrong pickup/delivery code: 400 with {@code INVALID_HANDOVER_CODE}. */
    @ExceptionHandler(com.yowyob.tiibntick.core.gofreelancer.domain.exception.InvalidHandoverCodeException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleInvalidHandoverCode(
            com.yowyob.tiibntick.core.gofreelancer.domain.exception.InvalidHandoverCodeException ex,
            ServerWebExchange exchange) {
        return error(HttpStatus.BAD_REQUEST, "Bad Request", ex.getMessage(),
                com.yowyob.tiibntick.core.gofreelancer.domain.exception.InvalidHandoverCodeException.CODE, exchange);
    }

    /** A verified identity is needed first (D-262): 403 with a stable code the apps turn into the verification screen. */
    @ExceptionHandler(com.yowyob.tiibntick.core.auth.domain.exception.IdentityRequiredException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleIdentityRequired(
            com.yowyob.tiibntick.core.auth.domain.exception.IdentityRequiredException ex, ServerWebExchange exchange) {
        return Mono.just(ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ErrorResponse(LocalDateTime.now(), HttpStatus.FORBIDDEN.value(), "Forbidden", ex.getReason(),
                        exchange.getRequest().getPath().value(), "IDENTITY_REQUIRED", ex.scope().name(), null)));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleResponseStatus(
            ResponseStatusException ex, ServerWebExchange exchange) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        String reason = ex.getReason() != null ? ex.getReason() : ex.getMessage();
        return error(status, status.getReasonPhrase(), reason, exchange);
    }

    /**
     * A validation failure of the common core (e.g. "Proof fileId is required"): documented as HTTP 422. Without this
     * handler the catch-all below answered 500 "An unexpected error occurred".
     */
    @ExceptionHandler(com.yowyob.tiibntick.common.exception.TntValidationException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleTntValidation(
            com.yowyob.tiibntick.common.exception.TntValidationException ex, ServerWebExchange exchange) {
        return error(HttpStatus.UNPROCESSABLE_ENTITY, "Unprocessable Entity", ex.getMessage(), exchange);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleIllegalArgument(
            IllegalArgumentException ex, ServerWebExchange exchange) {
        String msg = ex.getMessage() != null ? ex.getMessage() : "Invalid argument";
        HttpStatus status = msg.toLowerCase().contains("not found")
                ? HttpStatus.NOT_FOUND
                : HttpStatus.BAD_REQUEST;
        return error(status, status.getReasonPhrase(), msg, exchange);
    }

    @ExceptionHandler(DeliveryDomainException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleDeliveryDomain(
            DeliveryDomainException ex, ServerWebExchange exchange) {
        return error(HttpStatus.CONFLICT, "Conflict", ex.getMessage(), exchange);
    }

    @ExceptionHandler(IllegalStateException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleIllegalState(
            IllegalStateException ex, ServerWebExchange exchange) {
        return error(HttpStatus.CONFLICT, "Conflict", ex.getMessage(), exchange);
    }

    @ExceptionHandler(UnsupportedOperationException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleUnsupported(
            UnsupportedOperationException ex, ServerWebExchange exchange) {
        return error(HttpStatus.NOT_IMPLEMENTED, "Not Implemented", ex.getMessage(), exchange);
    }

    /**
     * {@code tnt.diagnostics.expose-database-cause}: also return the PostgreSQL message (it names the column or the
     * table) to the client. Off by default; a development setting. The SQLSTATE is always returned.
     */
    @org.springframework.beans.factory.annotation.Value("${tnt.diagnostics.expose-database-cause:false}")
    private boolean exposeDatabaseCause;

    @ExceptionHandler(Exception.class)
    public Mono<ResponseEntity<ErrorResponse>> handleGenericException(
            Exception ex, ServerWebExchange exchange) {
        String where = exchange.getRequest().getMethod() + " " + exchange.getRequest().getPath().value();
        var database = com.yowyob.tiibntick.core.delivery.adapter.in.web.DatabaseFailure.of(ex);
        if (database.isPresent()) {
            // A bad-grammar / data-exception error hides its cause behind "executeMany; bad SQL grammar [...]": the
            // SQLSTATE and the PostgreSQL message are what tell a missing column (42703) from a value too long for
            // its column (22001) or a missing privilege (42501).
            var cause = database.get();
            log.error("[Database] {} failed — SQLSTATE {} : {}", where, cause.sqlState(), cause.message(), ex);
            return error(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Internal Server Error",
                    // the exception text of a database failure names tables and columns: only the SQLSTATE goes out
                    // (audit 2026-12-25, F10); the full text stays in the log
                    "An unexpected error occurred" + cause.sqlStateSuffix()
                            + (exposeDatabaseCause ? " — " + cause.message() : ""),
                    exchange);
        }
        // the text of an unexpected exception can carry internals (SQL, paths, hosts): it is logged with a reference the
        // client can quote, never returned
        String reference = java.util.UUID.randomUUID().toString().substring(0, 8);
        log.error("[Unexpected] {} failed (ref {})", where, reference, ex);
        return error(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal Server Error",
                "An unexpected error occurred (ref " + reference + ")",
                exchange);
    }

    private static Mono<ResponseEntity<ErrorResponse>> error(
            HttpStatus status, String error, String message, ServerWebExchange exchange) {
        return error(status, error, message, null, exchange);
    }

    private static Mono<ResponseEntity<ErrorResponse>> error(
            HttpStatus status, String error, String message, String code, ServerWebExchange exchange) {
        ErrorResponse body = new ErrorResponse(
                LocalDateTime.now(),
                status.value(),
                error,
                message,
                exchange.getRequest().getPath().value(),
                code, null, null);
        return Mono.just(ResponseEntity.status(status).body(body));
    }

    @lombok.Data
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    public static class ErrorResponse {
        private LocalDateTime timestamp;
        private int status;
        private String error;
        private String message;
        private String path;
        /** Stable machine-readable code, only for refusals that clients must tell apart. */
        @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
        private String code;
        /** For {@code IDENTITY_REQUIRED}: what the verified identity is needed for (DELIVERY, WITHDRAWAL, RELAY_OPS...). */
        @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
        private String scope;
        /** For {@code HANDOVER_CODE_BLOCKED}: seconds before the step can be tried again (also the Retry-After header). */
        @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
        private Long retryAfterSeconds;
    }
}
