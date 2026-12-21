package com.yowyob.tiibntick.core.gofreelancer.application.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import java.util.UUID;


/** Go sees one tenant, the unique one, whatever the tenant of the token (no override, no switch). */
@DisplayName("Go-Freelancer has no tenant of its own (D-211, D-214)")
class TenantContextHolderTest {

    private final TenantContextHolder holder = new TenantContextHolder();

    @Test
    @DisplayName("every flow, with or without a caller, resolves the unique tenant")
    void everyFlowGetsTheUniqueTenant() {
        StepVerifier.create(holder.currentTenantId()).expectNext(TenantContextHolder.PLATFORM_TENANT).verifyComplete();
        StepVerifier.create(holder.currentTenantId()
                        .contextWrite(ctx -> ctx.put("tid", UUID.randomUUID())))
                .expectNext(TenantContextHolder.PLATFORM_TENANT).verifyComplete();
        org.assertj.core.api.Assertions.assertThat(TenantContextHolder.platformTenant())
                .isEqualTo(com.yowyob.tiibntick.common.tenant.PlatformTenant.id());
    }
}
