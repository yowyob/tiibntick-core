package com.yowyob.tiibntick.core.agency.org.hubops.application.service;

import com.yowyob.tiibntick.common.exception.TntNotFoundException;
import com.yowyob.tiibntick.common.exception.TntValidationException;
import com.yowyob.tiibntick.core.agency.org.adapter.out.clients.TrustPort;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyRelayHubR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.hubops.adapter.in.web.dto.HubParcelResponse;
import com.yowyob.tiibntick.core.agency.org.hubops.adapter.out.clients.InventoryCorePort;
import com.yowyob.tiibntick.core.agency.org.hubops.adapter.out.persistence.HubParcelRecordR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.hubops.application.mapper.HubParcelMapper;
import com.yowyob.tiibntick.core.agency.org.hubops.domain.HubParcelRecord;
import com.yowyob.tiibntick.core.agency.org.hubops.domain.support.TrackingCodeGenerator;
import com.yowyob.tiibntick.core.agency.eventing.application.port.AgencyEventPublisher;
import com.yowyob.tiibntick.core.agency.eventing.domain.event.HubParcelWithdrawn;
import com.yowyob.tiibntick.core.agency.eventing.domain.event.ParcelAtAgencyHub;
import com.yowyob.tiibntick.core.agency.eventing.domain.event.RelayHubCapacityAlert;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyRelayHubEntity;
import com.yowyob.tiibntick.core.geo.application.service.RelayScheduleService;
import com.yowyob.tiibntick.core.geo.domain.exception.RelayFullException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class HubParcelService {

    private final HubParcelRecordR2dbcRepository parcelRepo;
    private final AgencyRelayHubR2dbcRepository hubRepo;
    private final InventoryCorePort inventoryCore;
    private final HubOccupancyService occupancyService;
    private final AgencyEventPublisher eventPublisher;
    private final TrustPort trust;

    /**
     * @param overrideReason D-374 / D-379: when given (3 to 500 characters) the counter staff passes a closed or a full
     *                       relay; the reason and {@code overrideActorId} are logged. Absent: the rules apply.
     */
    public record DepositInput(
            UUID tenantId, UUID hubId, UUID missionId, String trackingCode, UUID packageId,
            UUID depositedByActorId, String depositedByLabel, String overrideReason, UUID overrideActorId) {

        public DepositInput(UUID tenantId, UUID hubId, UUID missionId, String trackingCode, UUID packageId,
                            UUID depositedByActorId, String depositedByLabel) {
            this(tenantId, hubId, missionId, trackingCode, packageId, depositedByActorId, depositedByLabel, null, null);
        }

        public DepositInput(UUID tenantId, UUID hubId, UUID missionId, String trackingCode, UUID packageId) {
            this(tenantId, hubId, missionId, trackingCode, packageId, null, null, null, null);
        }
    }

    public record WithdrawInput(
            UUID tenantId, String trackingCode, String withdrawnBy, boolean identityVerified,
            UUID pickedUpByActorId, String overrideReason, UUID overrideActorId) {

        public WithdrawInput(UUID tenantId, String trackingCode, String withdrawnBy, boolean identityVerified,
                             UUID pickedUpByActorId) {
            this(tenantId, trackingCode, withdrawnBy, identityVerified, pickedUpByActorId, null, null);
        }
    }

    /** Alert threshold of the occupancy (D-379), in percent of the declared capacity. */
    static final int ALERT_PERCENT = 90;
    /** Radius and number of the nearby relays proposed when a relay is full (D-379). */
    static final double NEARBY_RADIUS_KM = 15.0;
    static final int NEARBY_MAX = 5;

    private RelayScheduleService schedules;

    /** D-374 / D-379: opening hours and the log of the overrides. Optional (setter): absent, no hours are enforced. */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setSchedules(RelayScheduleService schedules) {
        this.schedules = schedules;
    }

    private Mono<Void> requireOpen(UUID hubId, String operation, String reason, UUID actor) {
        return schedules == null ? Mono.empty() : schedules.requireOpen(hubId, operation, reason, actor);
    }

    /**
     * D-379: takes the place of the parcel in one atomic statement. Above 100 % of the declared capacity the deposit is
     * refused (409 RELAY_FULL, with the nearby relays that have room) unless the counter staff forces it with a logged
     * reason. A hub with no declared capacity is not limited. The counter is then incremented here, once: the caller
     * must not increment it again.
     */
    private Mono<AgencyRelayHubEntity> takePlace(AgencyRelayHubEntity hub, DepositInput input) {
        int capacity = hub.getCapacityUnits() != null ? hub.getCapacityUnits() : 0;
        if (capacity <= 0) {
            return occupancyService.adjustOccupancy(input.tenantId(), input.hubId(), 1);
        }
        return hubRepo.reserveOccupancy(input.hubId(), input.tenantId()).flatMap(rows -> {
            if (rows > 0) {
                return hubRepo.findByIdAndTenantId(input.hubId(), input.tenantId());
            }
            if (RelayScheduleService.validReason(input.overrideReason()) && schedules != null) {
                return schedules.logOverride(input.hubId(), RelayScheduleService.OVERRIDE_FULL, "DEPOSIT",
                                input.overrideActorId(), input.overrideReason().trim())
                        .then(Mono.defer(() -> occupancyService.adjustOccupancy(input.tenantId(), input.hubId(), 1)));
            }
            return nearbyWithRoom(hub).flatMap(nearby -> Mono.<AgencyRelayHubEntity>error(
                    new RelayFullException(hub.getId(), capacity, nearby)));
        });
    }

    private Mono<List<RelayFullException.NearbyRelay>> nearbyWithRoom(AgencyRelayHubEntity hub) {
        if (hub.getLatitude() == null || hub.getLongitude() == null) {
            return Mono.just(List.of());
        }
        return hubRepo.findNearbyWithRoom(hub.getTenantId(), hub.getId(), hub.getLatitude(), hub.getLongitude(),
                        NEARBY_MAX * 3)
                .map(n -> new RelayFullException.NearbyRelay(n.getId(), n.getName(),
                        distanceKm(hub.getLatitude(), hub.getLongitude(), n.getLatitude(), n.getLongitude()),
                        Math.max(0, n.getCapacityUnits() - (n.getCurrentOccupancy() != null ? n.getCurrentOccupancy() : 0)),
                        n.getLatitude(), n.getLongitude()))
                .filter(n -> n.distanceKm() <= NEARBY_RADIUS_KM)
                .take(NEARBY_MAX)
                .collectList()
                .onErrorResume(e -> {
                    log.warn("Nearby relays of {} could not be listed: {}", hub.getId(), e.toString());
                    return Mono.just(List.of());
                });
    }

    /** Great-circle distance in km (haversine), rounded to 100 m. */
    static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2)) * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return Math.round(6371.0 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)) * 10.0) / 10.0;
    }

    /** D-379: once, when the occupancy crosses 90 % of the capacity (or reaches it), the operator is warned. */
    private Mono<Void> alertWhenCrossed(AgencyRelayHubEntity after, Instant now) {
        int capacity = after.getCapacityUnits() != null ? after.getCapacityUnits() : 0;
        int occupancy = after.getCurrentOccupancy() != null ? after.getCurrentOccupancy() : 0;
        if (capacity <= 0) {
            return Mono.empty();
        }
        int threshold = (int) Math.ceil(capacity * ALERT_PERCENT / 100.0);
        boolean full = occupancy >= capacity;
        if (occupancy != threshold && !(full && threshold != capacity)) {
            return Mono.empty();
        }
        log.warn("RELAY CAPACITY ALERT hub={} occupancy={}/{} full={}", after.getId(), occupancy, capacity, full);
        return eventPublisher.publish(new RelayHubCapacityAlert(UUID.randomUUID(), after.getId(), after.getTenantId(),
                        after.getId(), occupancy, capacity, full, now))
                .onErrorResume(e -> {
                    log.error("Capacity alert of hub {} not published: {}", after.getId(), e.toString());
                    return Mono.empty();
                });
    }

    /** The hub holding the parcel of this tracking code (404 when none), to check who may act on it (D-363). */
    public Mono<UUID> hubOfParcel(UUID tenantId, String trackingCode) {
        return parcelRepo.findByTrackingCodeAndTenantId(
                        trackingCode == null ? "" : trackingCode.trim().toUpperCase(), tenantId)
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "PARCEL_NOT_FOUND", "Colis introuvable pour ce code de suivi")))
                .map(entity -> entity.getHubId());
    }

    @Transactional
    public Mono<HubParcelResponse> deposit(DepositInput input) {
        Instant now = Instant.now();
        UUID packageId = input.packageId() != null ? input.packageId() : UUID.randomUUID();
        String trackingCode = (input.trackingCode() == null || input.trackingCode().isBlank())
                ? TrackingCodeGenerator.generate()
                : input.trackingCode().trim().toUpperCase();

        return hubRepo.findByIdAndTenantId(input.hubId(), input.tenantId())
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "HUB_NOT_FOUND", "Hub introuvable: " + input.hubId())))
                .flatMap(hub -> {
                    if (hub.getCoreHubId() == null) {
                        return Mono.error(new TntValidationException(
                                "Hub non synchronisé avec inventory-core (coreHubId manquant)."));
                    }
                    return requireOpen(input.hubId(), "DEPOSIT", input.overrideReason(), input.overrideActorId())
                            .then(Mono.defer(() -> takePlace(hub, input)))
                            .flatMap(afterTake -> alertWhenCrossed(afterTake, now)
                                    .then(Mono.defer(() -> depositRecorded(hub, input, packageId, trackingCode, now))));
                });
    }

    private Mono<HubParcelResponse> depositRecorded(AgencyRelayHubEntity hub, DepositInput input, UUID packageId,
                                                    String trackingCode, Instant now) {
        return Mono.defer(() -> {
                    HubParcelRecord record = HubParcelRecord.deposit(
                            UUID.randomUUID(), input.tenantId(), input.hubId(),
                            packageId, input.missionId(), trackingCode,
                            hub.getRetentionDelayHours() != null ? hub.getRetentionDelayHours() : 72,
                            now,
                            input.depositedByActorId(), input.depositedByLabel());
                    return inventoryCore.depositPackage(new InventoryCorePort.DepositPackageRequest(
                                    input.tenantId(), hub.getCoreHubId(), packageId,
                                    trackingCode, null, input.depositedByActorId(), null))
                            .doOnNext(view -> record.linkCoreEntry(view.id(), now))
                            .then(parcelRepo.save(HubParcelMapper.toEntity(record)))
                            .map(HubParcelMapper::toDomain)
                            .flatMap(saved -> eventPublisher.publish(new ParcelAtAgencyHub(
                                            UUID.randomUUID(), saved.getId(), saved.getTenantId(),
                                            saved.getHubId(), saved.getPackageId(), saved.getTrackingCode(),
                                            saved.getWithdrawalDeadline(), now))
                                    .thenReturn(saved))
                            .flatMap(saved -> trust.recordHubDeposit(new TrustPort.HubDepositTransaction(
                                            saved.getHubId(),
                                            saved.getPackageId(),
                                            saved.getMissionId() != null ? saved.getMissionId() : saved.getId(),
                                            saved.getTrackingCode(),
                                            now))
                                    .thenReturn(saved))
                            .map(HubParcelResponse::from);
        });
    }

    @Transactional
    public Mono<HubParcelResponse> withdraw(WithdrawInput input) {
        Instant now = Instant.now();
        return parcelRepo.findByTrackingCodeAndTenantId(input.trackingCode(), input.tenantId())
                .map(HubParcelMapper::toDomain)
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "PARCEL_NOT_FOUND", "Colis introuvable: " + input.trackingCode())))
                .flatMap(record -> requireOpen(record.getHubId(), "WITHDRAWAL", input.overrideReason(),
                                input.overrideActorId())
                        .then(Mono.defer(() -> inventoryCore.pickupPackage(
                                new InventoryCorePort.PickupPackageRequest(
                                        input.trackingCode(), input.pickedUpByActorId()))))
                        .then(Mono.defer(() -> {
                            record.withdraw(input.withdrawnBy(), input.identityVerified(),
                                    input.pickedUpByActorId(), now);
                            return parcelRepo.save(HubParcelMapper.toEntity(record));
                        }))
                        .map(HubParcelMapper::toDomain)
                        .flatMap(saved -> occupancyService.adjustOccupancy(
                                        input.tenantId(), saved.getHubId(), -1)
                                .thenReturn(saved))
                        .flatMap(saved -> eventPublisher.publish(new HubParcelWithdrawn(
                                        UUID.randomUUID(), saved.getId(), saved.getTenantId(),
                                        saved.getHubId(), saved.getPackageId(), saved.getTrackingCode(),
                                        input.withdrawnBy(), input.identityVerified(), now))
                                .thenReturn(saved))
                        .flatMap(saved -> trust.recordHubWithdrawal(new TrustPort.HubWithdrawalTransaction(
                                        saved.getHubId(),
                                        saved.getPackageId(),
                                        saved.getTrackingCode(),
                                        input.withdrawnBy(),
                                        input.identityVerified(),
                                        now))
                                .thenReturn(saved))
                        .map(HubParcelResponse::from));
    }

    public Flux<HubParcelResponse> listByHub(UUID tenantId, UUID hubId) {
        return parcelRepo.findByHubIdAndTenantId(hubId, tenantId)
                .map(HubParcelMapper::toDomain)
                .map(HubParcelResponse::from);
    }
}
