package com.yowyob.tiibntick.bootstrap.config;

import com.yowyob.tiibntick.common.tenant.PlatformTenant;
import com.yowyob.tiibntick.core.gofreelancer.application.service.TenantContextHolder;
import com.yowyob.tiibntick.core.roles.config.TntRolesProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("One platform tenant for the whole Core (roles, Go-Freelancer, accounting)")
class PlatformTenantConsistencyCheckTest {

    @Test
    @DisplayName("roles module and Go-Freelancer resolve the very same platform tenant")
    void sameTenantEverywhere() {
        UUID unique = PlatformTenant.id();
        assertThat(new TntRolesProperties().getPlatformTenantId()).isEqualTo(unique);
        assertThat(TenantContextHolder.PLATFORM_TENANT).isEqualTo(unique);
        assertThat(TenantContextHolder.platformTenant()).isEqualTo(unique);
    }

    @Test
    @DisplayName("agreeing Spring property passes")
    void agreeingPasses() {
        PlatformTenantConsistencyCheck.check(PlatformTenant.id().toString(), PlatformTenant.id());
    }

    @Test
    @DisplayName("a blank Spring property (variable absent) passes: the JVM-wide tenant is the only one")
    void blankPasses() {
        PlatformTenantConsistencyCheck.check("", PlatformTenant.id());
        PlatformTenantConsistencyCheck.check(null, PlatformTenant.id());
    }

    @Test
    @DisplayName("a Spring property that differs from the JVM-wide tenant stops the start-up with a clear message")
    void disagreementFailsFast() {
        assertThatThrownBy(() -> PlatformTenantConsistencyCheck.check(UUID.randomUUID().toString(), PlatformTenant.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Two different platform tenants")
                .hasMessageContaining("TNT_PLATFORM_TENANT_ID");
        assertThatThrownBy(() -> PlatformTenantConsistencyCheck.check("zzz", PlatformTenant.id()))
                .isInstanceOf(IllegalStateException.class);
    }
}
