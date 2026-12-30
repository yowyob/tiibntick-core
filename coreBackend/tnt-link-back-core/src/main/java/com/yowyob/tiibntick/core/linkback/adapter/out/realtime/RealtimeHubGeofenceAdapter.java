package com.yowyob.tiibntick.core.linkback.adapter.out.realtime;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.out.IHubGeofencePort;
import com.yowyob.tiibntick.core.realtime.application.port.in.IRegisterGeofenceZoneUseCase;
import com.yowyob.tiibntick.core.realtime.domain.model.GeoCoordinates;
import com.yowyob.tiibntick.core.realtime.domain.model.GeofenceZone;
import com.yowyob.tiibntick.core.realtime.domain.model.enums.GeofenceZoneType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * A relay point becomes a geofence of the realtime module: the zone id is derived from the hub id, so registering it
 * again only refreshes it, and the entry and exit events carry the hub id back to Link.
 */
@Slf4j
@Component
public class RealtimeHubGeofenceAdapter implements IHubGeofencePort {

    private final ObjectProvider<IRegisterGeofenceZoneUseCase> zones;
    private final double radiusMeters;

    public RealtimeHubGeofenceAdapter(ObjectProvider<IRegisterGeofenceZoneUseCase> zones,
                                      @Value("${tnt.link-back.geofence.hub-radius-meters:150}") double radiusMeters) {
        this.zones = zones;
        this.radiusMeters = radiusMeters;
    }

    public static String zoneIdOf(UUID hubId) {
        return UUID.nameUUIDFromBytes(("link-hub:" + hubId).getBytes(StandardCharsets.UTF_8)).toString();
    }

    @Override
    public Mono<Void> ensureZone(UUID tenantId, UUID hubId, String name, GeoPoint center) {
        IRegisterGeofenceZoneUseCase use = zones.getIfAvailable();
        if (use == null || center == null) {
            return Mono.empty();
        }
        GeofenceZone zone = GeofenceZone.builder().id(zoneIdOf(hubId)).tenantId(tenantId.toString())
                .name(name == null ? "Relay point" : name)
                .center(GeoCoordinates.of(center.latitude(), center.longitude())).radiusMeters(radiusMeters)
                .type(GeofenceZoneType.RELAY_HUB).linkedEntityId(hubId.toString()).build();
        return use.registerZone(zone).onErrorResume(e -> {
            log.warn("Geofence of relay point {} not registered: {}", hubId, e.toString());
            return Mono.empty();
        });
    }
}
