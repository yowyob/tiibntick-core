package com.yowyob.tiibntick.core.linkback.adapter.in.web.ratelimit;

import com.yowyob.tiibntick.common.ratelimit.RateLimiter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.UUID;

/**
 * Per-user, fixed-window throttle for the Link {@code /nearby} endpoints and the other Link actions that
 * need a budget ({@code NetworkNodeController}, {@code NetworkAlertController}, {@code LinkMapController},
 * {@code LinkPoolingController}, {@code PublicLinkMapController}).
 *
 * <p>Since audit REA-026 / SEC-013 the counting itself belongs to the application's single
 * {@link RateLimiter} (tnt-common-core); this class only keeps Link's vocabulary (user, endpoint, budget) and
 * its configured thresholds, unchanged: {@code tnt.link-back.nearby.rate-limit.max-requests} (30) per
 * {@code window-seconds} (60).
 *
 * @author Dilane PAFE
 */
@Slf4j
@Component
public class NearbyRateLimiter {

    private static final String BUCKET_PREFIX = "link:";

    private final RateLimiter limiter;
    private final int maxRequestsPerWindow;
    private final long windowSeconds;

    public NearbyRateLimiter(
            RateLimiter limiter,
            @Value("${tnt.link-back.nearby.rate-limit.max-requests:30}") int maxRequestsPerWindow,
            @Value("${tnt.link-back.nearby.rate-limit.window-seconds:60}") long windowSeconds) {
        this.limiter = limiter;
        this.maxRequestsPerWindow = maxRequestsPerWindow;
        this.windowSeconds = windowSeconds;
    }

    /**
     * @param tenantId caller's tenant
     * @param userId   caller's user id — the throttle key
     * @param endpoint short discriminator so nodes/alerts nearby endpoints don't share a bucket
     * @return {@code true} if this call is within the allowed rate, {@code false} if it must be rejected (HTTP 429)
     */
    public Mono<Boolean> tryAcquire(UUID tenantId, UUID userId, String endpoint) {
        return tryAcquire(tenantId + ":" + userId, endpoint, maxRequestsPerWindow, windowSeconds);
    }

    /**
     * Same fixed-window counter with its own budget, for the write actions (report an alert, light a beacon...)
     * and for anonymous callers, identified by whatever stable string the caller has (an IP address).
     *
     * @param bucket   who is being counted (tenant and user, or an IP address)
     * @param endpoint what is being counted
     */
    public Mono<Boolean> tryAcquire(String bucket, String endpoint, int maxRequests, long windowSeconds) {
        return limiter.tryAcquire(BUCKET_PREFIX + endpoint, bucket, maxRequests, Duration.ofSeconds(windowSeconds))
                .doOnNext(allowed -> {
                    if (!allowed) {
                        log.warn("Rate limit exceeded for {}", endpoint);
                    }
                });
    }
}
