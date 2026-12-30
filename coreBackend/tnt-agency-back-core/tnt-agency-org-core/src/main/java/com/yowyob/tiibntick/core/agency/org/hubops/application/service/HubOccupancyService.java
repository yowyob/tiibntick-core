package com.yowyob.tiibntick.core.agency.org.hubops.application.service;

import com.yowyob.tiibntick.common.exception.TntNotFoundException;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyRelayHubR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyRelayHubEntity;
import com.yowyob.tiibntick.core.agency.org.hubops.adapter.in.web.dto.HubOccupancyResponse;
import com.yowyob.tiibntick.core.agency.org.hubops.adapter.out.clients.InventoryCorePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class HubOccupancyService {

    private final AgencyRelayHubR2dbcRepository hubRepo;
    private final InventoryCorePort inventoryCore;

    /** A read: it never writes. The rate reported by the inventory is shown as is, the stored counter is left alone. */
    public Mono<HubOccupancyResponse> getOccupancy(UUID tenantId, UUID hubId) {
        return hubRepo.findByIdAndTenantId(hubId, tenantId)
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "HUB_NOT_FOUND", "Hub introuvable: " + hubId)))
                .flatMap(hub -> {
                    if (hub.getCoreHubId() == null) {
                        return Mono.just(fromEntity(hub, false));
                    }
                    return inventoryCore.getOccupancyRate(tenantId, hub.getCoreHubId())
                            .map(rate -> fromEntity(withRate(hub, rate), true))
                            .switchIfEmpty(Mono.just(fromEntity(hub, false)));
                });
    }

    /**
     * Changes the counter by {@code delta} in one atomic statement: no lost increment when two parcels arrive
     * together. The result stays between 0 and the capacity (the counter never claims more than the hub holds).
     */
    public Mono<AgencyRelayHubEntity> adjustOccupancy(UUID tenantId, UUID hubId, int delta) {
        return hubRepo.adjustOccupancy(hubId, tenantId, delta)
                .flatMap(rows -> rows == 0
                        ? Mono.<AgencyRelayHubEntity>error(new TntNotFoundException("HUB_NOT_FOUND", "Hub introuvable: " + hubId))
                        : hubRepo.findByIdAndTenantId(hubId, tenantId));
    }

    private static AgencyRelayHubEntity withRate(AgencyRelayHubEntity hub, double rate) {
        int capacity = hub.getCapacityUnits() != null ? hub.getCapacityUnits() : 0;
        int occupancy = (int) Math.round(capacity * Math.max(0.0, Math.min(1.0, rate)));
        AgencyRelayHubEntity view = new AgencyRelayHubEntity();
        org.springframework.beans.BeanUtils.copyProperties(hub, view);
        view.setCurrentOccupancy(Math.min(capacity, occupancy));
        return view;
    }

    private static HubOccupancyResponse fromEntity(AgencyRelayHubEntity hub, boolean fromCore) {
        int capacity = hub.getCapacityUnits() != null ? hub.getCapacityUnits() : 0;
        int occupancy = hub.getCurrentOccupancy() != null ? hub.getCurrentOccupancy() : 0;
        int available = Math.max(0, capacity - occupancy);
        return new HubOccupancyResponse(
                hub.getId(), occupancy, capacity, available, available > 0, fromCore);
    }
}
