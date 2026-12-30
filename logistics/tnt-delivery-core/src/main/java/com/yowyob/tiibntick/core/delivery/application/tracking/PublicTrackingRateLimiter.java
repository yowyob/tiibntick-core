package com.yowyob.tiibntick.core.delivery.application.tracking;

import com.yowyob.tiibntick.common.ratelimit.InMemoryRateLimiter;
import com.yowyob.tiibntick.common.ratelimit.RateLimiter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * Rate limit of the public tracking lookups per client IP (D-137): codes are guessable only by brute force, which
 * this window makes impractical. Fixed one-minute window counted by the shared {@link RateLimiter} of the
 * application (Redis when available, so the limit holds across instances; memory otherwise).
 *
 * <p>Used by every public tracking entry point: delivery-core {@code GET /deliveries/track/{code}} and Link
 * {@code GET /platform/link/parcels/track/{code}}; the realtime SSE stream ({@code /realtime/sse/tracking/{code}})
 * cannot reach this bean (realtime-core does not depend on delivery-core) — see the L2 report.
 */
@Component
public class PublicTrackingRateLimiter {

    static final String BUCKET = "public-tracking";
    private static final Duration WINDOW = Duration.ofMinutes(1);

    private final int limitPerMinute;
    private final RateLimiter limiter;

    public PublicTrackingRateLimiter(
            ObjectProvider<RateLimiter> limiter,
            @Value("${tnt.delivery.tracking.public-rate-limit-per-minute:30}") int limitPerMinute) {
        this.limiter = limiter.getIfAvailable(InMemoryRateLimiter::new);
        this.limitPerMinute = limitPerMinute;
    }

    /** @return whether one more lookup from {@code clientIp} is allowed in the current window */
    public Mono<Boolean> tryAcquire(String clientIp) {
        return limiter.tryAcquire(BUCKET, clientIp == null || clientIp.isBlank() ? "unknown" : clientIp,
                limitPerMinute, WINDOW);
    }

    public int limitPerMinute() {
        return limitPerMinute;
    }

    /**
     * The client address: the entry the trusted proxy appended to {@code X-Forwarded-For} (not the first one, which
     * the client writes), else the remote address — see {@link com.yowyob.tiibntick.common.net.ClientAddress}.
     */
    public static String clientIp(String forwardedFor, String remoteAddress) {
        return com.yowyob.tiibntick.common.net.ClientAddress.resolve(forwardedFor, remoteAddress);
    }
}
