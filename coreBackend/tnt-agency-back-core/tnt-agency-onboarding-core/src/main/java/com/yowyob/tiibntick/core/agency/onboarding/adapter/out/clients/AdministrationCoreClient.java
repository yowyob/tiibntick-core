package com.yowyob.tiibntick.core.agency.onboarding.adapter.out.clients;

import com.yowyob.tiibntick.core.administration.application.port.in.ManageTntPlatformOptionsUseCase;
import com.yowyob.tiibntick.core.administration.application.port.in.ProvisionTntRoleTemplatesUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * In-process adapter onto {@code tnt-administration-core} use cases.
 *
 * <p>Previously this re-entered the HTTP stack ({@code POST /api/v1/admin/...}) with the
 * administrator's JWT. The controllers read the tenant from that JWT (not from {@code X-Tenant-Id}),
 * so the role templates and platform options were provisioned for the <b>administrator's</b> tenant
 * instead of the candidate agency's, and the platform-admin authority checks could refuse the call.
 * Calling the use cases directly provisions the right tenant, like {@link OrganizationCoreClient}.
 */
@Component
public class AdministrationCoreClient implements AdministrationCorePort {

    private static final Logger log = LoggerFactory.getLogger(AdministrationCoreClient.class);

    private final ProvisionTntRoleTemplatesUseCase roleTemplates;
    private final ManageTntPlatformOptionsUseCase platformOptions;
    private final boolean failOnError;

    public AdministrationCoreClient(
            ProvisionTntRoleTemplatesUseCase roleTemplates,
            ManageTntPlatformOptionsUseCase platformOptions,
            @Value("${tnt.security.dev-auth:false}") boolean devAuthEnabled) {
        this.roleTemplates = roleTemplates;
        this.platformOptions = platformOptions;
        this.failOnError = !devAuthEnabled;
    }

    @Override
    public Mono<Void> provisionRoleTemplates(UUID tenantId, UUID organizationId, UUID actorUserId) {
        return roleTemplates.provisionForTenant(tenantId, organizationId, actorUserId)
                .onErrorResume(e -> handleError("provisionRoleTemplates", tenantId, e));
    }

    @Override
    public Mono<Void> initializePlatformOptions(UUID tenantId) {
        return platformOptions.initializeDefaultOptions(tenantId)
                .then()
                .onErrorResume(e -> handleError("initializePlatformOptions", tenantId, e));
    }

    private Mono<Void> handleError(String operation, UUID tenantId, Throwable e) {
        log.warn("[AdministrationCore] {} failed for tenant {}: {}", operation, tenantId, e.getMessage());
        if (failOnError) {
            return Mono.error(new IllegalStateException(
                    "Core administration " + operation + " failed: " + e.getMessage(), e));
        }
        return Mono.empty();
    }
}
