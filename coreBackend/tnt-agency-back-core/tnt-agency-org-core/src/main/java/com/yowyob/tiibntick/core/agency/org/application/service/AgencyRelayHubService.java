package com.yowyob.tiibntick.core.agency.org.application.service;

import com.yowyob.tiibntick.common.exception.TntConflictException;
import com.yowyob.tiibntick.common.exception.TntNotFoundException;
import com.yowyob.tiibntick.core.agency.org.adapter.in.web.dto.AgencyRelayHubResponse;
import com.yowyob.tiibntick.core.agency.org.adapter.out.clients.GeoRelayHubPort;
import com.yowyob.tiibntick.core.agency.org.adapter.out.clients.OrganizationCorePort;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyBranchR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyRegistryR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyRelayHubR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyBranchEntity;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyRegistryEntity;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyRelayHubEntity;
import com.yowyob.tiibntick.core.agency.org.application.mapper.AgencyOrgMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgencyRelayHubService {

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_OPEN = "OPEN";
    private static final String STATUS_CLOSED = "CLOSED";

    private final AgencyRelayHubR2dbcRepository hubRepo;
    private final AgencyRegistryR2dbcRepository agencyRepo;
    private final OrganizationCorePort organizationCore;
    private final AgencyBranchR2dbcRepository branchRepo;
    private final GeoRelayHubPort geoHubs;
    private final KernelAgencyBinding kernelAgencyBinding;

    public Flux<AgencyRelayHubResponse> listByAgency(UUID tenantId, UUID agencyId) {
        return requireAgency(agencyId, tenantId)
                .thenMany(hubRepo.findByAgencyIdAndTenantId(agencyId, tenantId))
                .map(AgencyOrgMapper::toHubResponse);
    }

    public Mono<AgencyRelayHubResponse> getById(UUID tenantId, UUID hubId) {
        return requireHub(hubId, tenantId).map(AgencyOrgMapper::toHubResponse);
    }

    @Transactional
    public Mono<AgencyRelayHubResponse> create(CreateHubInput input) {
        return loadAgency(input.agencyId(), input.tenantId())
                .flatMap(agency -> kernelAgencyBinding.require(agency, input.kernelAgencyId())
                        .then(Mono.defer(() -> resolveUniqueCode(input.code())))
                        .flatMap(code -> {
                            Instant now = Instant.now();
                            AgencyRelayHubEntity hub = AgencyRelayHubEntity.builder()
                                    .id(UUID.randomUUID())
                                    .tenantId(input.tenantId())
                                    .agencyId(input.agencyId())
                                    .branchId(input.branchId())
                                    .kernelAgencyId(input.kernelAgencyId())
                                    .name(input.name())
                                    .code(code)
                                    .status(STATUS_ACTIVE)
                                    .capacityUnits(input.capacityUnits())
                                    .currentOccupancy(0)
                                    .retentionDelayHours(input.retentionDelayHours())
                                    .openingHours(input.openingHours())
                                    .addrStreet(input.addrStreet())
                                    .addrQuarter(input.addrQuarter())
                                    .addrCity(input.addrCity())
                                    .addrCountry(input.addrCountry())
                                    .latitude(input.latitude())
                                    .longitude(input.longitude())
                                    .createdAt(now)
                                    .updatedAt(now)
                                    .version(0L)
                                    .build();
                            return hubRepo.save(hub)
                                    .flatMap(saved -> syncCoreHub(saved, agency).thenReturn(saved));
                        }))
                .map(AgencyOrgMapper::toHubResponse);
    }

    private Mono<String> resolveUniqueCode(String rawCode) {
        String base = rawCode == null ? "" : rawCode.trim();
        return hubRepo.existsByCode(base)
                .flatMap(exists -> {
                    if (!Boolean.TRUE.equals(exists)) {
                        return Mono.just(base);
                    }
                    String prefix = base.length() > 41 ? base.substring(0, 41) : base;
                    String candidate = prefix + "-"
                            + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
                    return hubRepo.existsByCode(candidate)
                            .flatMap(taken -> Boolean.TRUE.equals(taken)
                                    ? Mono.error(new TntConflictException(
                                            "HUB_CODE_TAKEN",
                                            "Un hub relais utilise déjà le code « " + base + " »."))
                                    : Mono.just(candidate));
                });
    }

    @Transactional
    public Mono<AgencyRelayHubResponse> configure(ConfigureHubInput input) {
        return requireHub(input.hubId(), input.tenantId())
                .flatMap(hub -> {
                    if (input.name() != null) hub.setName(input.name());
                    if (input.capacityUnits() != null) hub.setCapacityUnits(input.capacityUnits());
                    if (input.retentionDelayHours() != null) {
                        hub.setRetentionDelayHours(input.retentionDelayHours());
                    }
                    if (input.openingHours() != null) hub.setOpeningHours(input.openingHours());
                    hub.setUpdatedAt(Instant.now());
                    return hubRepo.save(hub);
                })
                .flatMap(hub -> mirrorInGeo(hub).thenReturn(hub))
                .map(AgencyOrgMapper::toHubResponse);
    }

    @Transactional
    public Mono<AgencyRelayHubResponse> attachToBranch(UUID tenantId, UUID hubId, UUID branchId) {
        return requireHub(hubId, tenantId)
                .flatMap(hub -> {
                    hub.setBranchId(branchId);
                    hub.setUpdatedAt(Instant.now());
                    return hubRepo.save(hub);
                })
                .map(AgencyOrgMapper::toHubResponse);
    }

    /** Sets (or clears, with a blank value) the cover photo URL of the relay point. */
    @Transactional
    public Mono<AgencyRelayHubResponse> updatePhoto(UUID tenantId, UUID hubId, String photoUrl) {
        return requireHub(hubId, tenantId)
                .flatMap(hub -> {
                    hub.setPhotoUrl(photoUrl == null || photoUrl.isBlank() ? null : photoUrl.trim());
                    hub.setUpdatedAt(Instant.now());
                    return hubRepo.save(hub);
                })
                .map(AgencyOrgMapper::toHubResponse);
    }

    @Transactional
    public Mono<AgencyRelayHubResponse> open(UUID tenantId, UUID hubId) {
        return setStatus(tenantId, hubId, STATUS_OPEN);
    }

    @Transactional
    public Mono<AgencyRelayHubResponse> close(UUID tenantId, UUID hubId) {
        return setStatus(tenantId, hubId, STATUS_CLOSED);
    }

    @Transactional
    public Mono<AgencyRelayHubResponse> assignOperator(UUID tenantId, UUID hubId,
                                                       UUID operatorUserId,
                                                       String operatorEmail,
                                                       String operatorName) {
        if (operatorUserId == null) {
            return Mono.error(new com.yowyob.tiibntick.common.exception.TntValidationException(
                    "operatorUserId is required"));
        }
        return requireHub(hubId, tenantId)
                .flatMap(hub -> {
                    hub.setOperatorUserId(operatorUserId);
                    hub.setOperatorEmail(operatorEmail);
                    hub.setOperatorName(operatorName);
                    hub.setUpdatedAt(Instant.now());
                    return hubRepo.save(hub);
                })
                .map(AgencyOrgMapper::toHubResponse);
    }

    public Mono<AgencyRelayHubResponse> findByOperatorUserId(UUID tenantId, UUID operatorUserId) {
        return hubRepo.findByOperatorUserIdAndTenantId(operatorUserId, tenantId)
                .map(AgencyOrgMapper::toHubResponse)
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "HUB_OPERATOR_NOT_FOUND",
                        "Aucun hub associé à ce compte gérant.")));
    }

    private Mono<AgencyRelayHubResponse> setStatus(UUID tenantId, UUID hubId, String status) {
        return requireHub(hubId, tenantId)
                .flatMap(hub -> {
                    hub.setStatus(status);
                    hub.setUpdatedAt(Instant.now());
                    return hubRepo.save(hub);
                })
                .map(AgencyOrgMapper::toHubResponse);
    }

    private Mono<AgencyRegistryEntity> loadAgency(UUID agencyId, UUID tenantId) {
        return agencyRepo.findByIdAndTenantId(agencyId, tenantId)
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "AGENCY_NOT_FOUND", "Agency not found: " + agencyId)));
    }

    private Mono<Void> requireAgency(UUID agencyId, UUID tenantId) {
        return loadAgency(agencyId, tenantId).then();
    }

    private Mono<AgencyRelayHubEntity> syncCoreHub(AgencyRelayHubEntity hub, AgencyRegistryEntity agency) {
        if (agency.getKernelOrganizationId() == null) {
            return Mono.just(hub);
        }
        if (hub.getLatitude() == null || hub.getLongitude() == null) {
            return Mono.just(hub);
        }
        String wkt = String.format("POINT(%f %f)", hub.getLongitude(), hub.getLatitude());
        return organizationCore.registerHub(new OrganizationCorePort.RegisterHubRequest(
                        agency.getTenantId(),
                        agency.getKernelOrganizationId(),
                        hub.getKernelAgencyId(),
                        hub.getName(),
                        hub.getCapacityUnits(),
                        wkt,
                        hub.getOpeningHours()))
                .flatMap(coreHubId -> {
                    hub.setCoreHubId(coreHubId);
                    hub.setUpdatedAt(Instant.now());
                    return hubRepo.save(hub);
                })
                .flatMap(saved -> mirrorInGeo(saved, agency).thenReturn(saved));
    }

    /**
     * D-224: the geo-core row that lets the platform find this relay point. Created under {@code coreHubId}; owned by
     * the Core branch of the point, or by the Core agency when it has no branch (a null owner would read as a
     * TiiBnTick POINT relay point). Skipped, with a log line, when the point has no coordinates or no Core id yet.
     */
    private Mono<Void> mirrorInGeo(AgencyRelayHubEntity hub) {
        if (hub.getCoreHubId() == null) {
            return Mono.empty();
        }
        return agencyRepo.findByIdAndTenantId(hub.getAgencyId(), hub.getTenantId())
                .flatMap(agency -> mirrorInGeo(hub, agency));
    }

    private Mono<Void> mirrorInGeo(AgencyRelayHubEntity hub, AgencyRegistryEntity agency) {
        if (hub.getCoreHubId() == null || hub.getLatitude() == null || hub.getLongitude() == null) {
            return Mono.empty();
        }
        Mono<UUID> owner = hub.getBranchId() == null
                ? Mono.justOrEmpty(agency.getCoreAgencyId())
                : branchRepo.findByIdAndTenantId(hub.getBranchId(), hub.getTenantId())
                        .mapNotNull(AgencyBranchEntity::getCoreBranchId)
                        .switchIfEmpty(Mono.justOrEmpty(agency.getCoreAgencyId()));
        return owner
                .flatMap(ownerId -> geoHubs.registerAgencyHub(new GeoRelayHubPort.RegisterAgencyHubRequest(
                        hub.getCoreHubId(), hub.getTenantId(), ownerId,
                        hub.getLatitude(), hub.getLongitude(), hub.getName(), hub.getAddrCity(),
                        hub.getCapacityUnits() != null ? hub.getCapacityUnits() : 1,
                        hub.getOperatorUserId() != null ? hub.getOperatorUserId().toString() : null)))
                .switchIfEmpty(Mono.fromRunnable(() -> log.warn(
                        "Relay point {} has no Core branch or Core agency yet: no geo-core mirror", hub.getId())));
    }

    private Mono<AgencyRelayHubEntity> requireHub(UUID hubId, UUID tenantId) {
        return hubRepo.findByIdAndTenantId(hubId, tenantId)
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "HUB_NOT_FOUND", "Relay hub not found: " + hubId)));
    }

    public record CreateHubInput(
            UUID tenantId, UUID agencyId, UUID branchId, UUID kernelAgencyId,
            String name, String code,
            String addrCity, String addrCountry, String addrStreet, String addrQuarter,
            Double latitude, Double longitude,
            int capacityUnits, int retentionDelayHours, String openingHours) {}

    public record ConfigureHubInput(
            UUID tenantId, UUID hubId,
            String name, Integer capacityUnits, Integer retentionDelayHours, String openingHours) {}
}
