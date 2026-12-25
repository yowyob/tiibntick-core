package com.yowyob.tiibntick.core.agency.org.application.service;

import com.yowyob.tiibntick.common.exception.TntConflictException;
import com.yowyob.tiibntick.common.exception.TntValidationException;
import com.yowyob.tiibntick.core.agency.org.adapter.out.clients.KernelAgencyPort;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyBranchR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyRelayHubR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyRegistryEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * D-224 — a branch or an agency relay point is backed by a Kernel AGENCY created beforehand on the Kernel.
 *
 * <p>Before a branch or a relay point is created, this gate checks that the Kernel agency was chosen, that it belongs
 * to the company's Kernel organization and is active (read with the caller's own JWT), and that no other branch or
 * relay point already uses it: one Kernel site, one product site.
 */
@Component
@RequiredArgsConstructor
public class KernelAgencyBinding {

    private final KernelAgencyPort kernelAgencies;
    private final AgencyBranchR2dbcRepository branchRepo;
    private final AgencyRelayHubR2dbcRepository hubRepo;

    /** A Kernel agency of the company's organization, offered in the branch / relay point creation forms. */
    public record Choice(UUID id, String code, String name, boolean active, boolean alreadyUsed) {}

    /** The Kernel agencies of the organization (read with the caller's JWT), flagged when already taken. */
    public Flux<Choice> listChoices(AgencyRegistryEntity agency) {
        if (agency.getKernelOrganizationId() == null) {
            return Flux.error(new TntValidationException(
                    "KERNEL_ORGANIZATION_REQUIRED",
                    "L'agence n'est pas liée à une organisation Kernel.",
                    null));
        }
        return kernelAgencies.listOrganizationAgencies(agency.getKernelOrganizationId())
                .concatMap(info -> Mono.zip(
                                branchRepo.existsByKernelAgencyId(info.id()).defaultIfEmpty(false),
                                hubRepo.existsByKernelAgencyId(info.id()).defaultIfEmpty(false))
                        .map(used -> new Choice(
                                info.id(), info.code(), info.name(), info.active(), used.getT1() || used.getT2())));
    }

    /** Completes empty when {@code kernelAgencyId} can back a new branch / relay point of {@code agency}. */
    public Mono<Void> require(AgencyRegistryEntity agency, UUID kernelAgencyId) {
        if (kernelAgencyId == null) {
            return Mono.error(new TntValidationException(
                    "KERNEL_AGENCY_REQUIRED",
                    "Choisissez l'agence Kernel correspondante : créez-la d'abord sur le Kernel, "
                            + "puis sélectionnez-la ici.",
                    null));
        }
        if (agency.getKernelOrganizationId() == null) {
            return Mono.error(new TntValidationException(
                    "KERNEL_ORGANIZATION_REQUIRED",
                    "L'agence n'est pas liée à une organisation Kernel.",
                    null));
        }
        return Mono.zip(
                        branchRepo.existsByKernelAgencyId(kernelAgencyId).defaultIfEmpty(false),
                        hubRepo.existsByKernelAgencyId(kernelAgencyId).defaultIfEmpty(false))
                .flatMap(used -> used.getT1() || used.getT2()
                        ? Mono.<Void>error(new TntConflictException(
                                "KERNEL_AGENCY_ALREADY_USED",
                                "Cette agence Kernel est déjà utilisée par une antenne ou un hub relais."))
                        : Mono.<Void>empty())
                .then(Mono.defer(() -> kernelAgencies.requireActiveAgencyOfOrganization(
                        agency.getKernelOrganizationId(), kernelAgencyId)))
                .then();
    }
}
