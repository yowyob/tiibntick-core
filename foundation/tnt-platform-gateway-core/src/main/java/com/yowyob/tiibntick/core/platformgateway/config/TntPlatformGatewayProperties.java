package com.yowyob.tiibntick.core.platformgateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Map;

/**
 * Configuration properties for the platform → Core gateway (see
 * {@code docs/auth/platform-client-management-design.md}). Platform clients themselves
 * are entirely DB-backed (no static config list) — see {@code PlatformClientAdminService}
 * / {@code /api/v1/admin/platform-clients}.
 *
 * <p>Example YAML:
 * <pre>
 * tnt:
 *   platform-gateway:
 *     client-cache-ttl: PT45S
 *     sso-app-redirect-urls:
 *       HRM: https://hrm.yowyob.com/sso/callback
 * </pre>
 *
 * @author MANFOUO Braun
 */
@ConfigurationProperties(prefix = "tnt.platform-gateway")
public class TntPlatformGatewayProperties {

    /**
     * {@code app code -> redirect base URL}, used by the optional
     * {@code POST /api/v1/sso/yowyob/launch} composite endpoint.
     */
    private Map<String, String> ssoAppRedirectUrls = Map.of();

    /** Short-TTL in-process cache for the DB-backed client/scope lookup (decided 2026-07-08: TTL-only, no active invalidation broadcast). */
    private Duration clientCacheTtl = Duration.ofSeconds(45);

    public Map<String, String> getSsoAppRedirectUrls() { return ssoAppRedirectUrls; }
    public void setSsoAppRedirectUrls(Map<String, String> ssoAppRedirectUrls) { this.ssoAppRedirectUrls = ssoAppRedirectUrls; }

    public Duration getClientCacheTtl() { return clientCacheTtl; }
    public void setClientCacheTtl(Duration clientCacheTtl) { this.clientCacheTtl = clientCacheTtl; }

    /** Throttling of the platform gateway (audit SEC-013, IDF-006), counted by the application's single rate limiter. */
    private RateLimit rateLimit = new RateLimit();

    public RateLimit getRateLimit() { return rateLimit; }
    public void setRateLimit(RateLimit rateLimit) { this.rateLimit = rateLimit; }

    /**
     * Thresholds, all per minute and per (platform client, caller address). Properties:
     * {@code tnt.platform-gateway.rate-limit.*}. The Kernel limits per account; the Core sees every end user of a
     * BFF under that BFF's key, so these are ceilings against loops and floods, not per-person quotas.
     */
    public static class RateLimit {
        /** Master switch; leave on. */
        private boolean enabled = true;
        /** Routes that send a code or a message (OTP, forgot-password, verification requests, password-reset issue): SMS/e-mail cost. */
        private int sensitivePerMinute = 20;
        /** Routes that check a secret (login, OTP check, MFA, reset, identify, confirm...). */
        private int credentialPerMinute = 60;
        /** Rejected API-key attempts per (client id, caller address) before further attempts answer 429 without any BCrypt work. */
        private int keyFailuresPerMinute = 20;
        /** How long an unknown client id is remembered, so a flood of made-up ids costs no database read. */
        private Duration unknownClientTtl = Duration.ofSeconds(15);

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public int getSensitivePerMinute() { return sensitivePerMinute; }
        public void setSensitivePerMinute(int sensitivePerMinute) { this.sensitivePerMinute = sensitivePerMinute; }
        public int getCredentialPerMinute() { return credentialPerMinute; }
        public void setCredentialPerMinute(int credentialPerMinute) { this.credentialPerMinute = credentialPerMinute; }
        public int getKeyFailuresPerMinute() { return keyFailuresPerMinute; }
        public void setKeyFailuresPerMinute(int keyFailuresPerMinute) { this.keyFailuresPerMinute = keyFailuresPerMinute; }
        public Duration getUnknownClientTtl() { return unknownClientTtl; }
        public void setUnknownClientTtl(Duration unknownClientTtl) { this.unknownClientTtl = unknownClientTtl; }
    }
}
