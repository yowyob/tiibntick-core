package com.yowyob.tiibntick.core.agency.org.adapter.out.clients;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Output port — the agencies (sites) of a Kernel organization (D-224).
 *
 * <p>A branch or an agency relay point of the product is backed by a Kernel AGENCY created beforehand on the Kernel
 * (dev.yowyob.com). The product never creates it: it lists the agencies of the company's organization with the
 * <b>caller's own JWT</b> (the owner can read their organization; the platform service account cannot) and keeps the
 * chosen id.
 */
public interface KernelAgencyPort {

    /** A Kernel agency, reduced to what the product needs. */
    record KernelAgencyInfo(UUID id, String code, String name, boolean active) {}

    /** Every non-deleted agency of the organization, readable by the caller. */
    Flux<KernelAgencyInfo> listOrganizationAgencies(UUID organizationId);

    /**
     * Verifies that {@code kernelAgencyId} is an active agency of {@code organizationId}.
     * Fails with a business error when it is not, or when the caller cannot read the organization.
     */
    Mono<KernelAgencyInfo> requireActiveAgencyOfOrganization(UUID organizationId, UUID kernelAgencyId);
}
