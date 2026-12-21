package com.yowyob.tiibntick.core.agency.org.adapter.out.clients;

import com.yowyob.tiibntick.core.geo.application.port.in.IManageRelayHubUseCase;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** In-process implementation of {@link GeoRelayHubPort} on top of geo-core's {@link IManageRelayHubUseCase}. */
@Component
public class GeoRelayHubClient implements GeoRelayHubPort {

    private static final Logger log = LoggerFactory.getLogger(GeoRelayHubClient.class);

    private final IManageRelayHubUseCase manageRelayHub;

    public GeoRelayHubClient(IManageRelayHubUseCase manageRelayHub) {
        this.manageRelayHub = manageRelayHub;
    }

    @Override
    public Mono<Void> registerAgencyHub(RegisterAgencyHubRequest r) {
        return manageRelayHub.registerAgencyHub(r.hubId(), r.tenantId(), r.ownerId(),
                        GeoPoint.of(r.latitude(), r.longitude()), r.name(), r.cityCode(), r.capacitySlots(),
                        r.operatorActorId())
                .doOnSuccess(hub -> log.info("[Geo] Agency relay point mirrored hubId={} owner={}", r.hubId(), r.ownerId()))
                .doOnError(e -> log.warn("[Geo] Agency relay point mirror failed hubId={}: {}", r.hubId(), e.getMessage()))
                .then();
    }
}
