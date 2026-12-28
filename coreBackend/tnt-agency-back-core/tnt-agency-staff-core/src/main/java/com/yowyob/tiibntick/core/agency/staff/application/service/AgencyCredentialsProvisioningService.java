package com.yowyob.tiibntick.core.agency.staff.application.service;

import com.yowyob.tiibntick.common.exception.TntValidationException;
import com.yowyob.tiibntick.core.agency.staff.application.port.out.AgencyEmployeeInvitePort;
import com.yowyob.tiibntick.core.roles.application.port.in.AssignTntRoleUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.Locale;
import java.util.UUID;

/**
 * Opens access for agency staff / deliverers: the Kernel invites the person into the agency's organization and
 * emails the link where they set their own password; the Core grants the TiiBnTick role.
 */
@Service
public class AgencyCredentialsProvisioningService {

    private static final Logger log = LoggerFactory.getLogger(AgencyCredentialsProvisioningService.class);

    private final AgencyEmployeeInvitePort employeeInvitePort;
    private final ObjectProvider<AssignTntRoleUseCase> assignTntRoleUseCase;

    public AgencyCredentialsProvisioningService(
            AgencyEmployeeInvitePort employeeInvitePort,
            ObjectProvider<AssignTntRoleUseCase> assignTntRoleUseCase) {
        this.employeeInvitePort = employeeInvitePort;
        this.assignTntRoleUseCase = assignTntRoleUseCase;
    }

    public Mono<ProvisionedAccess> provision(ProvisionRequest request) {
        if (request.email() == null || request.email().isBlank() || !request.email().contains("@")) {
            return Mono.error(new TntValidationException(
                    "EMAIL_REQUIRED",
                    "Un email valide est requis pour envoyer l'invitation.",
                    null));
        }
        if (request.kernelOrganizationId() == null) {
            return Mono.error(new TntValidationException(
                    "KERNEL_ORGANIZATION_REQUIRED",
                    "L'agence n'est pas liée à une organisation Kernel — impossible d'envoyer l'invitation.",
                    null));
        }
        if (request.tntRoleCode() == null || request.tntRoleCode().isBlank()) {
            return Mono.error(new TntValidationException("tntRoleCode is required"));
        }

        String email = request.email().trim().toLowerCase(Locale.ROOT);
        NameParts name = splitName(request.fullName());

        return employeeInvitePort.invite(new AgencyEmployeeInvitePort.InviteCommand(
                        request.tenantId(),
                        request.kernelOrganizationId(),
                        request.kernelAgencyId(),
                        name.firstName(),
                        name.lastName(),
                        email,
                        request.roleLabel()))
                .flatMap(invited -> assignRole(request, invited.userId())
                        .thenReturn(new ProvisionedAccess(
                                invited.userId(),
                                invited.actorId() != null ? invited.actorId() : invited.userId(),
                                email)));
    }

    private Mono<Void> assignRole(ProvisionRequest request, UUID userId) {
        AssignTntRoleUseCase assign = assignTntRoleUseCase.getIfAvailable();
        if (assign == null) {
            log.warn("[AgencyCredentials] AssignTntRoleUseCase unavailable — skipping role {}",
                    request.tntRoleCode());
            return Mono.empty();
        }
        // Scoped permissions are matched against the token's aid, the Kernel agency id (D-224).
        UUID scopeId = request.kernelAgencyId() != null ? request.kernelAgencyId() : request.agencyId();
        return assign.assignRole(request.tenantId(), userId, request.tntRoleCode(), scopeId)
                .doOnSuccess(r -> log.info("[AgencyCredentials] Role {} assigned to user {}",
                        request.tntRoleCode(), userId))
                .doOnError(e -> log.warn("[AgencyCredentials] Role assignment failed user={} role={}: {}",
                        userId, request.tntRoleCode(), e.getMessage()))
                .onErrorResume(e -> Mono.empty())
                .then();
    }

    static NameParts splitName(String fullName) {
        String trimmed = fullName != null ? fullName.trim() : "";
        if (trimmed.isEmpty()) {
            return new NameParts("User", "Agency");
        }
        String[] parts = trimmed.split("\\s+", 2);
        String first = parts[0];
        String last = parts.length > 1 ? parts[1] : parts[0];
        return new NameParts(first, last);
    }

    /** @param kernelAgencyId Kernel agency (site) of the member's branch or hub; {@code null} when none. */
    public record ProvisionRequest(
            UUID tenantId,
            UUID agencyId,
            UUID kernelOrganizationId,
            UUID kernelAgencyId,
            String fullName,
            String email,
            String tntRoleCode,
            String roleLabel) {
    }

    public record ProvisionedAccess(
            UUID userId,
            UUID actorId,
            String email) {
    }

    record NameParts(String firstName, String lastName) {
    }
}
