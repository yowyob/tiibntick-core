package com.yowyob.tiibntick.core.gofreelancer.application.service;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Go-Freelancer has no tenant of its own (decisions D-211, D-214, chantier « tenant unique », 2026-12-20).
 *
 * <p>Every account and every space sit in the one Kernel tenant ({@code tnt.platform.tenant-id}); the isolation between
 * spaces is made by the identifiers of the people and of their organisations, never by the tenant. This class only
 * hands that single value to the shared Core tables and ports that still take a tenant argument (Agency and Market
 * write the same tables). Nothing here reads the tenant of the caller's token and nothing changes tenant halfway
 * through a flow (the former market perimeter switch, D-208, and {@code underTenant}, C-56, are gone).
 *
 * @author François-Charles ATANGA
 */
@Component
public class TenantContextHolder {

    /** The unique tenant, for the shared Core tables and for flows without an HTTP context (Kafka, schedulers). */
    public static final UUID PLATFORM_TENANT = com.yowyob.tiibntick.common.tenant.PlatformTenant.id();

    /** The unique tenant, as a publisher so existing reactive flows keep their shape. */
    public Mono<UUID> currentTenantId() {
        return Mono.just(PLATFORM_TENANT);
    }

    /** The unique tenant for non-reactive code (Kafka consumers). */
    public static UUID platformTenant() {
        return PLATFORM_TENANT;
    }

    /** The tenant Go writes its shared rows under: the unique tenant. */
    public static UUID marketTenant() {
        return PLATFORM_TENANT;
    }
}
