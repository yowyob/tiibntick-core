package com.yowyob.tiibntick.common.tenant;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * The ONE tenant where every TiiBnTick user lives (decisions D-211, D-216): the Kernel's unique tenant, which holds
 * all the spaces created in the Kernel side by side. It is <b>not</b> a system tenant: it carries no right at all.
 * It is only the value used when a record has no tenant of its own (background / Kafka flows with no HTTP security
 * context) and the place where the TiiBnTick role definitions are declared.
 *
 * <p>It is resolved once, in this order:
 * <ol>
 *   <li>JVM system property {@code tnt.platform.tenant-id} (used by the Maven test runs);</li>
 *   <li>environment variable {@code TNT_PLATFORM_TENANT_ID};</li>
 *   <li>the built-in {@link #DEFAULT_ID}, so that a deployment whose environment file predates the single-tenant
 *       change (and that the maintainer cannot edit) still starts. The value is an identifier, not a secret and not
 *       a privilege: the platform tenant carries no right (D-211), administrators come from the registry
 *       ({@code TNT_FIRST_ADMIN_USER_IDS} / granted accounts). A value that IS configured but is not a UUID still
 *       fails the start-up.</li>
 * </ol>
 * It is read from the environment rather than from Spring because several services hold it in
 * {@code static final} fields initialised at class-load time; the bootstrap module fails the start-up when the
 * Spring property disagrees with this value (see {@code PlatformTenantConsistencyCheck}).
 *
 * @author MANFOUO Braun
 */
public final class PlatformTenant {

    public static final String SYSTEM_PROPERTY = "tnt.platform.tenant-id";
    public static final String ENV_VARIABLE = "TNT_PLATFORM_TENANT_ID";

    /** Unique tenant used when neither the property nor the environment variable is set (D-223). */
    public static final UUID DEFAULT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    private static final class Holder {
        static final UUID RESOLVED = resolve(System::getProperty, System::getenv);
    }

    private PlatformTenant() {
    }

    /** The unique tenant of this JVM: the configured one, else {@link #DEFAULT_ID}. */
    public static UUID id() {
        return Holder.RESOLVED;
    }

    /**
     * Identity used as the "author" of automatic actions (SLA monitors, schedulers…), derived
     * deterministically from the platform tenant so that no second literal has to be configured.
     */
    public static UUID systemActorId() {
        return UUID.nameUUIDFromBytes(("tnt-system-actor|" + id()).getBytes(StandardCharsets.UTF_8));
    }

    /** True when nothing is configured, i.e. the built-in {@link #DEFAULT_ID} is in use. */
    public static boolean usesDefault() {
        return firstNonBlank(System.getProperty(SYSTEM_PROPERTY), System.getenv(ENV_VARIABLE)) == null;
    }

    /** Resolution rule, exposed for tests. */
    public static UUID resolve(UnaryOperator<String> systemProperty, UnaryOperator<String> environment) {
        String raw = firstNonBlank(systemProperty.apply(SYSTEM_PROPERTY), environment.apply(ENV_VARIABLE));
        if (raw == null) {
            return DEFAULT_ID;
        }
        try {
            return UUID.fromString(raw.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("Invalid platform tenant id '" + raw + "' (" + ENV_VARIABLE + " / "
                    + SYSTEM_PROPERTY + " must be a UUID)", ex);
        }
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) {
            return a;
        }
        return b != null && !b.isBlank() ? b : null;
    }
}
