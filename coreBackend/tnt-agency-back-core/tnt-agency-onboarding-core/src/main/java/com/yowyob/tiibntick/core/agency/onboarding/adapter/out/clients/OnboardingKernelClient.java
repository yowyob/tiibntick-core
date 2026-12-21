package com.yowyob.tiibntick.core.agency.onboarding.adapter.out.clients;

import com.yowyob.tiibntick.core.administration.onboarding.application.port.in.AgencyOnboardingUseCase;
import com.yowyob.tiibntick.core.administration.onboarding.domain.model.AgencyKernelIdentityRequest;
import com.yowyob.tiibntick.core.administration.onboarding.domain.model.ApproveAgencyOnboardingRequest;
import com.yowyob.tiibntick.core.administration.onboarding.domain.model.AssignAgencyOwnerRoleRequest;
import com.yowyob.tiibntick.core.agency.onboarding.config.AgencyOnboardingProperties;
import com.yowyob.tiibntick.core.agency.onboarding.domain.OnboardingApplication;
import com.yowyob.tiibntick.core.agency.org.adapter.in.web.dto.AgencyRegistryResponse;
import com.yowyob.tiibntick.common.exception.TntUnauthorizedException;
import com.yowyob.tiibntick.common.exception.TntValidationException;
import com.yowyob.tiibntick.core.administration.onboarding.domain.exception.AgencyOnboardingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * In-process adapter onto {@link AgencyOnboardingUseCase} (platform onboarding
 * orchestrator in {@code tnt-administration-core}).
 *
 * <p>Previously this called {@code POST http://localhost:8080/api/v1/onboarding/...}
 * via {@code agencyPlatformWebClient}, which re-entered the platform gateway and
 * required {@code X-Client-Id}/{@code X-Api-Key} with scope {@code ONBOARDING:*} —
 * a frequent source of 401 on admin approve. Calling the use case in-process skips
 * that loopback. Phase 1 still forwards the candidate JWT; Phase 2 passes a null
 * Bearer so {@code KernelOnboardingGatewayAdapter} uses the Kernel service-account
 * WebClient (TNT_ADMIN JWT would ACCESS_DENIED on organizations.create).
 */
@Component
public class OnboardingKernelClient implements OnboardingKernelPort {

    private static final Logger log = LoggerFactory.getLogger(OnboardingKernelClient.class);
    private static final String LOGISTICS_SERVICE = "LOGISTICS";
    private static final String AGENCY_ADMIN_ROLE = "AGENCY_ADMIN";

    private final AgencyOnboardingUseCase agencyOnboarding;
    private final AgencyOnboardingProperties onboardingProperties;
    private final WebClient kernelUserWebClient;
    private final boolean failOnError;

    public OnboardingKernelClient(
            AgencyOnboardingUseCase agencyOnboarding,
            AgencyOnboardingProperties onboardingProperties,
            @Qualifier("kernelUserWebClient") WebClient kernelUserWebClient,
            @Value("${tnt.security.dev-auth:false}") boolean devAuthEnabled) {
        this.agencyOnboarding = agencyOnboarding;
        this.onboardingProperties = onboardingProperties;
        this.kernelUserWebClient = kernelUserWebClient;
        this.failOnError = !devAuthEnabled;
    }

    @Override
    public Mono<Void> verifyOrganizationAsCaller(UUID organizationId) {
        if (!failOnError) {
            return Mono.empty();
        }
        // kernelUserWebClient relays the caller's Bearer (the candidate owner at link time).
        return kernelUserWebClient.get()
                .uri("/api/organizations/{id}", organizationId)
                .retrieve()
                .toBodilessEntity()
                .then()
                .onErrorResume(WebClientResponseException.class, e -> {
                    int status = e.getStatusCode().value();
                    if (status == 404) {
                        return Mono.error(new TntValidationException(
                                "KERNEL_ORGANIZATION_NOT_FOUND",
                                "Organisation Kernel introuvable : " + organizationId, null));
                    }
                    if (status == 401 || status == 403) {
                        return Mono.error(new TntUnauthorizedException(
                                "KERNEL_ORGANIZATION_FORBIDDEN",
                                "Cette organisation Kernel n'est pas accessible avec votre compte : "
                                        + "seul son propriétaire peut la lier à l'agence."));
                    }
                    return Mono.error(e);
                })
                // Kernel unreachable / 5xx: do not block the candidate; the admin review remains.
                .onErrorResume(e -> !(e instanceof TntValidationException)
                                && !(e instanceof TntUnauthorizedException),
                        e -> {
                            log.warn("[Core] Could not verify Kernel organization {} as caller: {}",
                                    organizationId, e.getMessage());
                            return Mono.empty();
                        });
    }

    @Override
    public Mono<UUID> onboardApplicantBusinessActor(AgencyRegistryResponse agency, OnboardingApplication app) {
        String ownerName = nullToEmpty(app.getOwnerName());
        if (ownerName.isBlank()) {
            ownerName = agency.name();
        }
        AgencyKernelIdentityRequest request = new AgencyKernelIdentityRequest(
                ownerName, organizationCode(agency), true);
        return currentBearerAuthorization()
                .flatMap(bearer -> agencyOnboarding.createKernelIdentity(request, bearer))
                .map(response -> {
                    if (response.kernelBusinessActorId() == null) {
                        throw new IllegalStateException("Core kernel-identity response missing actor id");
                    }
                    return response.kernelBusinessActorId();
                });
    }

    @Override
    public Mono<ProvisionResult> provisionOrganization(ProvisionRequest request) {
        AgencyRegistryResponse agency = request.agency();
        OnboardingApplication app = request.application();
        UUID tenantId = agency.tenantId();

        return resolveBusinessActorId(agency, app)
                .flatMap(actorId -> approveInProcess(agency, app, actorId, request.defaultCurrency()))
                .onErrorResume(e -> handleProvisionError(tenantId, agency.id(), e));
    }

    @Override
    public Mono<Void> assignAgencyManagerRole(
            UUID agencyId,
            UUID tenantId,
            UUID organizationId,
            UUID ownerUserId,
            UUID reviewerId) {
        AssignAgencyOwnerRoleRequest request = new AssignAgencyOwnerRoleRequest(
                organizationId, ownerUserId, AGENCY_ADMIN_ROLE);
        // Null Bearer → Kernel service-account (see KernelOnboardingGatewayAdapter).
        return agencyOnboarding.assignOwnerRole(request, null)
                .then()
                // The candidate created this organization on the Kernel itself, so they already own it there;
                // the platform service account is not a member and is refused (ACCESS_DENIED). The TiiBnTick
                // side (local role + AGENCY_MANAGER staff) is still created by the approval.
                .onErrorResume(e -> isKernelAccessDenied(e), e -> {
                    log.warn("[Core] assignAgencyManagerRole skipped for organization {}: Kernel denied the "
                                    + "service account on the candidate's private organization ({})",
                            organizationId, e.getMessage());
                    return Mono.empty();
                })
                .onErrorResume(e -> handleError("assignAgencyManagerRole", tenantId, e));
    }

    private Mono<ProvisionResult> approveInProcess(
            AgencyRegistryResponse agency,
            OnboardingApplication app,
            UUID actorId,
            String defaultCurrency) {
        List<String> serviceCodes = new ArrayList<>();
        serviceCodes.addAll(onboardingProperties.getFinanceServiceCodes());
        serviceCodes.addAll(onboardingProperties.getHrmServiceCodes());

        String legalName = nullToEmpty(app.getLegalName());
        if (legalName.isBlank()) {
            legalName = agency.name();
        }
        String currency = defaultCurrency != null && !defaultCurrency.isBlank() ? defaultCurrency : "XAF";

        ApproveAgencyOnboardingRequest request = new ApproveAgencyOnboardingRequest(
                agency.tenantId(),
                actorId,
                organizationCode(agency),
                LOGISTICS_SERVICE,
                agency.name(),
                legalName,
                nullToEmpty(app.getOwnerEmail()),
                nullToEmpty(agency.registrationNumber()),
                currency,
                onboardingProperties.isProvisionCommercialServices(),
                onboardingProperties.getCommercialPlan(),
                serviceCodes,
                "Approved by TiiBnTick Agency onboarding",
                app.getApplicantUserId(),
                AGENCY_ADMIN_ROLE);

        // Null Bearer → KernelOnboardingGatewayAdapter uses kernelServiceAccountWebClient.
        return agencyOnboarding.approve(request, null)
                .map(response -> new ProvisionResult(
                        response.kernelOrganizationId(),
                        response.kernelBusinessActorId() != null
                                ? response.kernelBusinessActorId()
                                : actorId,
                        response.coreAgencyId(),
                        response.tntRolesProvisioned(),
                        response.platformOptionsInitialized(),
                        response.ownerRoleAssignmentId()));
    }

    private Mono<String> currentBearerAuthorization() {
        return ReactiveSecurityContextHolder.getContext()
                .mapNotNull(ctx -> {
                    if (ctx.getAuthentication() instanceof JwtAuthenticationToken jwt) {
                        return "Bearer " + jwt.getToken().getTokenValue();
                    }
                    return null;
                })
                .defaultIfEmpty("");
    }

    private Mono<UUID> resolveBusinessActorId(AgencyRegistryResponse agency, OnboardingApplication app) {
        if (agency.kernelBusinessActorId() != null) {
            return Mono.just(agency.kernelBusinessActorId());
        }
        if (app.getKernelBusinessActorId() != null) {
            return Mono.just(app.getKernelBusinessActorId());
        }
        return Mono.error(new IllegalStateException(
                "Identité Kernel candidat manquante. "
                        + "Le propriétaire doit compléter la phase 1 avant l'approbation admin."));
    }

    private Mono<ProvisionResult> handleProvisionError(UUID tenantId, UUID agencyId, Throwable e) {
        log.warn("[Core] provisionOrganization failed tenant={} agency={}: {}",
                tenantId, agencyId, e.getMessage());
        if (failOnError) {
            return Mono.error(new IllegalStateException(
                    "Approbation onboarding via Core échouée : " + e.getMessage(), e));
        }
        return Mono.empty();
    }

    private Mono<Void> handleError(String operation, UUID tenantId, Throwable e) {
        log.warn("[Core] {} failed for tenant {}: {}", operation, tenantId, e.getMessage());
        if (failOnError) {
            return Mono.error(new IllegalStateException(
                    "Core " + operation + " failed: " + e.getMessage(), e));
        }
        return Mono.empty();
    }

    private static boolean isKernelAccessDenied(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof WebClientResponseException w
                    && (w.getStatusCode().value() == 403 || w.getStatusCode().value() == 401)) {
                return true;
            }
            if (t instanceof AgencyOnboardingException a && a.getMessage() != null
                    && a.getMessage().contains("ACCESS_DENIED")) {
                return true;
            }
        }
        return false;
    }

    private static String organizationCode(AgencyRegistryResponse agency) {
        String registration = agency.registrationNumber();
        if (registration != null && !registration.isBlank()) {
            return registration.trim().toUpperCase().replaceAll("[^A-Z0-9_-]", "-");
        }
        return "TNT-AGENCY-" + agency.id().toString().substring(0, 8).toUpperCase();
    }

    private static String nullToEmpty(String value) {
        return value != null ? value : "";
    }
}
