package com.yowyob.tiibntick.bootstrap.config;

import com.yowyob.tiibntick.common.ratelimit.InMemoryRateLimiter;
import com.yowyob.tiibntick.common.ratelimit.RateLimiter;
import com.yowyob.tiibntick.common.ratelimit.RedisRateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;

/**
 * The application's single {@link RateLimiter} (audit REA-026 / SEC-013): tracking lookups, Link throttles and the
 * platform gateway's authentication routes all count through it.
 *
 * <p>{@code tnt.rate-limit.store}: {@code auto} (default) — Redis when the application has a reactive Redis template
 * (the limit then holds across instances), memory otherwise; {@code redis} — same, but fails at start-up without
 * Redis; {@code memory} — per instance, expiring and bounded. A Redis failure at run time falls back to local
 * counting, see {@link RedisRateLimiter}.
 */
@Configuration(proxyBeanMethods = false)
public class TntRateLimitConfig {

    private static final Logger log = LoggerFactory.getLogger(TntRateLimitConfig.class);

    @Bean
    public RateLimiter tntRateLimiter(@Qualifier("reactiveStringRedisTemplate") ObjectProvider<ReactiveStringRedisTemplate> redis,
                                      @Value("${tnt.rate-limit.store:auto}") String store) {
        String mode = store == null ? "auto" : store.trim().toLowerCase();
        if (!mode.equals("auto") && !mode.equals("redis") && !mode.equals("memory")) {
            throw new IllegalStateException("tnt.rate-limit.store must be auto, redis or memory, got '" + store + "'");
        }
        if (mode.equals("memory")) {
            log.info("Rate limiter: in-memory (per instance)");
            return new InMemoryRateLimiter();
        }
        ReactiveStringRedisTemplate template = redis.getIfAvailable();
        if (template == null) {
            if (mode.equals("redis")) {
                throw new IllegalStateException("tnt.rate-limit.store=redis but no reactive Redis template is available");
            }
            log.info("Rate limiter: in-memory (no Redis template)");
            return new InMemoryRateLimiter();
        }
        log.info("Rate limiter: Redis (shared by the instances), local fallback on failure");
        return new RedisRateLimiter(template);
    }
}
