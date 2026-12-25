package com.yowyob.tiibntick.core.agency.org.adapter.in.web.dto;

import java.time.Instant;
import java.util.UUID;

public record AgencyBranchResponse(
        UUID id,
        UUID tenantId,
        UUID agencyId,
        String name,
        String code,
        UUID managerId,
        ManagerResponse manager,
        String status,
        UUID coreBranchId,
        UUID kernelAgencyId,
        String photoUrl,
        AddressResponse address,
        Instant createdAt,
        Instant updatedAt
) {
    public AgencyBranchResponse withManager(ManagerResponse manager) {
        return new AgencyBranchResponse(id, tenantId, agencyId, name, code, managerId, manager, status,
                coreBranchId, kernelAgencyId, photoUrl, address, createdAt, updatedAt);
    }

    /** Staff member managing the branch; {@code null} when none is assigned. */
    public record ManagerResponse(UUID id, String fullName, String email, String phone, String role) {}

    public record AddressResponse(
            String street, String landmark, String quarter,
            String city, String region, String country, String postalCode,
            Double lat, Double lon) {}
}
