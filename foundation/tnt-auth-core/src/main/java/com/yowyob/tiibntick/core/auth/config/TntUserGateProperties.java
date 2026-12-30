package com.yowyob.tiibntick.core.auth.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the person gate (D-257, D-262). {@code mode} is the rollback switch of every lot of the person registry:
 * {@code OFF} touches nothing, {@code OBSERVE} records people and logs what would be refused, {@code ENFORCE} refuses.
 */
@ConfigurationProperties(prefix = "tnt.user.gate")
public class TntUserGateProperties {

    public enum Mode { OFF, OBSERVE, ENFORCE }

    private Mode mode = Mode.OBSERVE;

    /** How long a person's standing is kept in memory by an instance (Q3b: at most 60 s to take effect elsewhere). */
    private Duration cacheTtl = Duration.ofSeconds(60);

    /** Upper bound of the in-memory standing cache; the cache is emptied when it is reached. */
    private int cacheMaxEntries = 50_000;

    public Mode getMode() { return mode; }
    public void setMode(Mode mode) { this.mode = mode; }
    public Duration getCacheTtl() { return cacheTtl; }
    public void setCacheTtl(Duration cacheTtl) { this.cacheTtl = cacheTtl; }
    public int getCacheMaxEntries() { return cacheMaxEntries; }
    public void setCacheMaxEntries(int cacheMaxEntries) { this.cacheMaxEntries = cacheMaxEntries; }
}
