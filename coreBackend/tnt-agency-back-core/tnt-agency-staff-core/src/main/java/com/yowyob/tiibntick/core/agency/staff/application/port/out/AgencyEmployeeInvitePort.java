package com.yowyob.tiibntick.core.agency.staff.application.port.out;

import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Invites a person into the agency's Kernel organization ({@code POST /api/employees/invite}).
 * The Kernel prepares the account when needed and emails the invitation itself.
 */
public interface AgencyEmployeeInvitePort {

    Mono<InvitedEmployee> invite(InviteCommand command);

    /** @param kernelAgencyId Kernel agency (site) of the member; {@code null} = whole organization. */
    record InviteCommand(
            UUID tenantId,
            UUID kernelOrganizationId,
            UUID kernelAgencyId,
            String firstName,
            String lastName,
            String email,
            String jobTitle) {
    }

    record InvitedEmployee(UUID userId, UUID actorId, String email) {
    }
}
