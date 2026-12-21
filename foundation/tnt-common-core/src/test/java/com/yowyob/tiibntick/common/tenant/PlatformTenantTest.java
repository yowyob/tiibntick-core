package com.yowyob.tiibntick.common.tenant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("PlatformTenant — the single TiiBnTick tenant: configured value, else the built-in default")
class PlatformTenantTest {

    private static final UUID CONFIGURED = UUID.fromString("b8b17c6e-9bbd-4b4b-8d54-b162cabeea64");

    private static UUID resolve(Map<String, String> props, Map<String, String> env) {
        return PlatformTenant.resolve(props::get, env::get);
    }

    @Test
    @DisplayName("with nothing configured (old server environment file) the built-in unique tenant applies (D-223)")
    void builtInDefault() {
        assertThat(resolve(Map.of(), Map.of())).isEqualTo(PlatformTenant.DEFAULT_ID);
        assertThat(resolve(Map.of("tnt.platform.tenant-id", "  "), Map.of("TNT_PLATFORM_TENANT_ID", "")))
                .isEqualTo(PlatformTenant.DEFAULT_ID);
        assertThat(PlatformTenant.DEFAULT_ID).hasToString("11111111-1111-1111-1111-111111111111");
    }

    @Test
    @DisplayName("a legacy TNT_SYSTEM_TENANT_ID in the environment never influences the platform tenant")
    void legacySystemTenantVariableIgnored() {
        assertThat(resolve(Map.of(), Map.of("TNT_SYSTEM_TENANT_ID", "fbd90da6-0000-4000-8000-000000000000")))
                .isEqualTo(PlatformTenant.DEFAULT_ID);
    }

    @Test
    @DisplayName("TNT_PLATFORM_TENANT_ID is the source of truth")
    void environment() {
        assertThat(resolve(Map.of(), Map.of("TNT_PLATFORM_TENANT_ID", CONFIGURED.toString()))).isEqualTo(CONFIGURED);
    }

    @Test
    @DisplayName("the JVM property wins over the environment; surrounding blanks are trimmed")
    void propertyWins() {
        UUID other = UUID.randomUUID();
        assertThat(resolve(Map.of("tnt.platform.tenant-id", other.toString()),
                Map.of("TNT_PLATFORM_TENANT_ID", CONFIGURED.toString()))).isEqualTo(other);
        assertThat(resolve(Map.of(), Map.of("TNT_PLATFORM_TENANT_ID", " " + CONFIGURED + " "))).isEqualTo(CONFIGURED);
    }

    @Test
    @DisplayName("a value that is not a UUID fails loudly")
    void invalidValue() {
        assertThatThrownBy(() -> resolve(Map.of(), Map.of("TNT_PLATFORM_TENANT_ID", "not-a-uuid")))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("TNT_PLATFORM_TENANT_ID");
    }

    @Test
    @DisplayName("the system actor is derived from the system tenant: stable, and different from it")
    void systemActorIsDerived() {
        assertThat(PlatformTenant.systemActorId()).isEqualTo(PlatformTenant.systemActorId())
                .isNotEqualTo(PlatformTenant.id());
    }
}
