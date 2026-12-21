package com.yowyob.tiibntick.bootstrap.config;

import com.yowyob.tiibntick.common.tenant.PlatformTenant;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * TiiBnTick has exactly ONE platform tenant (the unique tenant of all its users, never a system tenant). {@code static final} fields in several modules
 * (Go-Freelancer, accounting…) read it through {@link PlatformTenant#id()} (system property /
 * {@code TNT_PLATFORM_TENANT_ID}), while the roles module reads {@code tnt.platform.tenant-id}
 * from Spring. This guard refuses to start if the two disagree — typically because the
 * property was set in a YAML file instead of through {@code TNT_PLATFORM_TENANT_ID}. {@code application.yml}
 * leaves the property blank when the variable is absent: the JVM-wide value (possibly the built-in default of
 * {@link PlatformTenant#DEFAULT_ID}) then applies and the start-up only logs it (D-223).
 *
 * @author MANFOUO Braun
 */
@Component
public class PlatformTenantConsistencyCheck {

    private static final Logger log = LoggerFactory.getLogger(PlatformTenantConsistencyCheck.class);

    private final String configured;

    public PlatformTenantConsistencyCheck(
            @Value("${tnt.platform.tenant-id:}") String configured) {
        this.configured = configured;
    }

    @PostConstruct
    void verify() {
        check(configured, PlatformTenant.id());
        if (PlatformTenant.usesDefault()) {
            log.warn("{} is not set: using the built-in unique tenant {}. This is expected on a deployment whose "
                    + "environment file predates the single-tenant change; set the variable to pin it explicitly.",
                    PlatformTenant.ENV_VARIABLE, PlatformTenant.DEFAULT_ID);
        }
    }

    static void check(String configured, UUID effective) {
        if (configured == null || configured.isBlank()) {
            return; // nothing configured on the Spring side: the JVM-wide value is the only one
        }
        UUID springValue;
        try {
            springValue = UUID.fromString(configured.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("tnt.platform.tenant-id is not a UUID: '" + configured + "'", ex);
        }
        if (!springValue.equals(effective)) {
            throw new IllegalStateException("Two different platform tenants configured: tnt.platform.tenant-id="
                    + springValue + " but the JVM-wide platform tenant is " + effective + ". Set ONLY the environment "
                    + "variable " + PlatformTenant.ENV_VARIABLE + " (or the JVM property " + PlatformTenant.SYSTEM_PROPERTY
                    + "); do not hard-code the value in a YAML file.");
        }
    }
}
