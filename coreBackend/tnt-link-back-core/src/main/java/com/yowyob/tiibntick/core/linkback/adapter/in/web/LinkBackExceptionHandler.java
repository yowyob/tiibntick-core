package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import com.yowyob.tiibntick.core.delivery.domain.exception.DeliveryNotFoundException;
import com.yowyob.tiibntick.core.linkback.domain.exception.NearbyRateLimitExceededException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.time.Instant;

/**
 * Exception handler for tnt-link-back-core's inbound web adapters.
 *
 * <p>Currently only maps {@link NearbyRateLimitExceededException} (Phase 0 stop-gap,
 * Chantier G — see docs/audits/remediation/phase-0-critical.md) to HTTP 429.
 * Pre-existing domain exceptions in this module (e.g. {@code NetworkNodeDomainException},
 * {@code NetworkAlertDomainException}, {@code DaoZoneDomainException}) are intentionally
 * left untouched here — mapping them is out of scope for this stop-gap and falls
 * through to the generic reactive error handling already in place.
 *
 * @author Dilane PAFE
 */
@Slf4j
@RestControllerAdvice(basePackages = "com.yowyob.tiibntick.core.linkback.adapter.in.web")
public class LinkBackExceptionHandler {

    @ExceptionHandler(NearbyRateLimitExceededException.class)
    public Mono<ProblemDetail> handleRateLimitExceeded(NearbyRateLimitExceededException ex) {
        log.warn("Nearby rate limit exceeded: {}", ex.getMessage());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
        pd.setType(URI.create("urn:tiibntick:link:nearby-rate-limit-exceeded"));
        pd.setTitle("Too Many Requests");
        pd.setProperty("timestamp", Instant.now());
        return Mono.just(pd);
    }

    /** Unknown tracking code on the public tracking endpoint: a client error, not a server fault. */
    @ExceptionHandler(com.yowyob.tiibntick.core.linkback.domain.exception.LinkAccessDeniedException.class)
    public Mono<ProblemDetail> handleAccessDenied(com.yowyob.tiibntick.core.linkback.domain.exception.LinkAccessDeniedException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
        pd.setType(URI.create("urn:tiibntick:link:forbidden"));
        pd.setTitle("Forbidden");
        pd.setProperty("timestamp", Instant.now());
        return Mono.just(pd);
    }

    @ExceptionHandler(com.yowyob.tiibntick.core.linkback.domain.exception.RoadRouteUnavailableException.class)
    public Mono<ProblemDetail> handleNoRoad(com.yowyob.tiibntick.core.linkback.domain.exception.RoadRouteUnavailableException ex) {
        log.warn("No road available: {}", ex.getMessage());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, ex.getMessage());
        pd.setType(URI.create("urn:tiibntick:link:road-unavailable"));
        pd.setTitle("Road unavailable");
        pd.setProperty("timestamp", Instant.now());
        return Mono.just(pd);
    }

    @ExceptionHandler(com.yowyob.tiibntick.core.linkback.domain.exception.DaoRuleViolationException.class)
    public Mono<ProblemDetail> handleRuleViolation(com.yowyob.tiibntick.core.linkback.domain.exception.DaoRuleViolationException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
        pd.setType(URI.create("urn:tiibntick:link:dao-rule-violation"));
        pd.setTitle("Zone rules not met");
        pd.setProperty("violations", ex.violations().stream()
                .map(com.yowyob.tiibntick.core.linkback.adapter.in.web.response.DaoRuleResponses.Violation::of).toList());
        pd.setProperty("timestamp", Instant.now());
        return Mono.just(pd);
    }

    @ExceptionHandler(com.yowyob.tiibntick.core.linkback.domain.exception.BoardListingException.class)
    public Mono<ProblemDetail> handleBoardListing(com.yowyob.tiibntick.core.linkback.domain.exception.BoardListingException ex) {
        HttpStatus status = ex.getMessage() != null && ex.getMessage().startsWith("Board entry not found")
                ? HttpStatus.NOT_FOUND : HttpStatus.CONFLICT;
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
        pd.setType(URI.create("urn:tiibntick:link:board-listing"));
        pd.setTitle(status == HttpStatus.NOT_FOUND ? "Not Found" : "Board entry unavailable");
        pd.setProperty("timestamp", Instant.now());
        return Mono.just(pd);
    }

    @ExceptionHandler(com.yowyob.tiibntick.core.linkback.domain.exception.PoolingException.class)
    public Mono<ProblemDetail> handlePooling(com.yowyob.tiibntick.core.linkback.domain.exception.PoolingException ex) {
        HttpStatus status = ex.getMessage() != null && ex.getMessage().startsWith("Pooling suggestion not found")
                ? HttpStatus.NOT_FOUND : HttpStatus.CONFLICT;
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
        pd.setType(URI.create("urn:tiibntick:link:pooling"));
        pd.setTitle(status == HttpStatus.NOT_FOUND ? "Not Found" : "Pooling step unavailable");
        pd.setProperty("timestamp", Instant.now());
        return Mono.just(pd);
    }

    @ExceptionHandler(com.yowyob.tiibntick.core.linkback.domain.exception.ChallengeException.class)
    public Mono<ProblemDetail> handleChallenge(com.yowyob.tiibntick.core.linkback.domain.exception.ChallengeException ex) {
        boolean missing = ex.getMessage() != null && ex.getMessage().contains("not found");
        HttpStatus status = missing ? HttpStatus.NOT_FOUND : HttpStatus.BAD_REQUEST;
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
        pd.setType(URI.create("urn:tiibntick:link:challenge"));
        pd.setTitle(missing ? "Not Found" : "Invalid challenge");
        pd.setProperty("timestamp", Instant.now());
        return Mono.just(pd);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public Mono<ProblemDetail> handleBadArgument(IllegalArgumentException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        pd.setType(URI.create("urn:tiibntick:link:bad-request"));
        pd.setTitle("Bad Request");
        pd.setProperty("timestamp", Instant.now());
        return Mono.just(pd);
    }

    @ExceptionHandler(DeliveryNotFoundException.class)
    public Mono<ProblemDetail> handleDeliveryNotFound(DeliveryNotFoundException ex) {
        log.debug("Parcel tracking lookup failed: {}", ex.getMessage());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Parcel not found");
        pd.setType(URI.create("urn:tiibntick:link:parcel-not-found"));
        pd.setTitle("Not Found");
        pd.setProperty("timestamp", Instant.now());
        return Mono.just(pd);
    }
}
