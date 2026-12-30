package com.yowyob.tiibntick.core.linkback.adapter.out.persistence;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.adapter.out.persistence.entity.NetworkNodeEntity;
import com.yowyob.tiibntick.core.linkback.adapter.out.persistence.repository.NetworkNodeR2dbcRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.NetworkNodeRepository;
import com.yowyob.tiibntick.core.linkback.domain.model.LocationSharing;
import com.yowyob.tiibntick.core.linkback.domain.model.NetworkNode;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class NetworkNodePersistenceAdapter implements NetworkNodeRepository {

    private final NetworkNodeR2dbcRepository r2dbcRepository;

    @Override
    public Mono<NetworkNode> save(NetworkNode node) {
        NetworkNodeEntity entity = toEntity(node);
        // The domain object does not carry the row version, so the stored one is read back: writing version 0
        // over a row already at version 1+ makes every second update fail with an optimistic-locking error.
        return r2dbcRepository.findById(entity.getId())
                .map(stored -> {
                    entity.setNew(false);
                    entity.setVersion(stored.getVersion());
                    // The standing flag is written only by setHiddenByStanding (the sanction events): a copy of the node
                    // read before a sanction must not write the old value back over it.
                    entity.setHiddenByStanding(stored.isHiddenByStanding());
                    return entity;
                })
                .defaultIfEmpty(entity)
                .flatMap(r2dbcRepository::save)
                .map(this::toDomain);
    }

    @Override
    public Mono<NetworkNode> findById(UUID tenantId, UUID nodeId) {
        return r2dbcRepository.findByIdAndTenantId(nodeId, tenantId).map(this::toDomain);
    }

    @Override
    public Mono<NetworkNode> findByRefId(UUID tenantId, UUID refId) {
        return r2dbcRepository.findByTenantIdAndRefId(tenantId, refId).map(this::toDomain);
    }

    @Override
    public Flux<NetworkNode> findByRefIds(UUID tenantId, Collection<UUID> refIds) {
        return r2dbcRepository.findByTenantIdAndRefIdIn(tenantId, refIds).map(this::toDomain);
    }

    @Override
    public Flux<NetworkNode> findWithinBoundingBox(UUID tenantId, double minLat, double minLng, double maxLat, double maxLng) {
        return r2dbcRepository.findWithinBoundingBox(tenantId, minLat, maxLat, minLng, maxLng).map(this::toDomain);
    }

    @Override
    public Flux<NetworkNode> findMembersWithinBoundingBox(UUID tenantId, com.yowyob.tiibntick.core.linkback.domain.model.KernelScope scope,
                                                          UUID contextId, double minLat, double minLng, double maxLat, double maxLng) {
        return (scope == com.yowyob.tiibntick.core.linkback.domain.model.KernelScope.AGENCY
                ? r2dbcRepository.findAgencyMembersWithinBoundingBox(tenantId, contextId, minLat, maxLat, minLng, maxLng)
                : r2dbcRepository.findOrganizationMembersWithinBoundingBox(tenantId, contextId, minLat, maxLat, minLng, maxLng))
                .map(this::toDomain);
    }

    @Override
    public Flux<NetworkNode> findTopRanked(UUID tenantId, int limit) {
        return r2dbcRepository.findTopRanked(tenantId, limit).map(this::toDomain);
    }

    @Override
    public Flux<NetworkNode> findAllByRefId(UUID refId) {
        return r2dbcRepository.findByRefId(refId).map(this::toDomain);
    }

    @Override
    public Flux<NetworkNode> searchByText(UUID tenantId, String likePattern, Collection<String> refTypes, int limit) {
        return r2dbcRepository.searchByText(tenantId, likePattern, refTypes, limit).map(this::toDomain);
    }

    @Override
    public Mono<Long> setHiddenByStanding(UUID refId, boolean hidden) {
        return r2dbcRepository.setHiddenByStanding(refId, hidden);
    }

    @Override
    public Mono<Integer> deactivateExpiredBeacons(java.time.Instant now) {
        return r2dbcRepository.deactivateExpiredBeacons(now);
    }

    private NetworkNodeEntity toEntity(NetworkNode node) {
        return NetworkNodeEntity.builder()
                .id(node.getId())
                .tenantId(node.getTenantId())
                .refType(node.getRefType().name())
                .refId(node.getRefId())
                .status(node.getStatus().name())
                .trustScore(node.getTrustScore())
                .gamificationLevel(node.getGamificationLevel())
                .communityScore(node.getCommunityScore())
                .latitude(node.getLastKnownLocation() != null ? node.getLastKnownLocation().latitude() : null)
                .longitude(node.getLastKnownLocation() != null ? node.getLastKnownLocation().longitude() : null)
                .heading(node.getHeading())
                .description(node.getDescription())
                .declaredZoneName(node.getDeclaredZoneName())
                .declaredCity(node.getDeclaredCity())
                .declaredCapacityParcels(node.getDeclaredCapacityParcels())
                .badges(String.join(",", node.getBadges()))
                .lastZoneId(node.getLastZoneId())
                .zoneTransitionCount(node.getZoneTransitionCount())
                .deliveredCount(node.getDeliveredCount())
                .polVerified(node.isPolVerified())
                .polPeerCount(node.getPolPeerCount())
                .polVerifiedAt(node.getPolVerifiedAt())
                .didIdentifier(node.getDidIdentifier())
                .didIssuer(node.getDidIssuer())
                .didVerifiedAt(node.getDidVerifiedAt())
                .beaconActive(node.isBeaconActive())
                .beaconMessage(node.getBeaconMessage())
                .beaconExpiresAt(node.getBeaconExpiresAt())
                .beaconRadiusKm(node.getBeaconRadiusKm())
                .lastSeenAt(node.getLastSeenAt())
                .displayName(node.getDisplayName())
                .projected(node.isProjected())
                .locationSharing(node.getLocationSharing().name())
                .hiddenByAdmin(node.isHiddenByAdmin())
                                .kernelOrganizationId(node.getKernelOrganizationId())
                .kernelAgencyId(node.getKernelAgencyId())
                .createdAt(node.getCreatedAt())
                .updatedAt(node.getUpdatedAt())
                .isNew(true)
                .build();
    }

    private NetworkNode toDomain(NetworkNodeEntity entity) {
        GeoPoint location = entity.getLatitude() != null && entity.getLongitude() != null
                ? GeoPoint.of(entity.getLatitude(), entity.getLongitude())
                : null;
        Set<String> badges = entity.getBadges() == null || entity.getBadges().isBlank()
                ? new HashSet<>()
                : Arrays.stream(entity.getBadges().split(",")).collect(Collectors.toSet());
        return NetworkNode.builder()
                .id(entity.getId())
                .tenantId(entity.getTenantId())
                .refType(NodeRefType.valueOf(entity.getRefType()))
                .refId(entity.getRefId())
                .status(NodeStatus.valueOf(entity.getStatus()))
                .trustScore(entity.getTrustScore())
                .gamificationLevel(entity.getGamificationLevel())
                .communityScore(entity.getCommunityScore())
                .lastKnownLocation(location)
                .heading(entity.getHeading())
                .description(entity.getDescription())
                .declaredZoneName(entity.getDeclaredZoneName())
                .declaredCity(entity.getDeclaredCity())
                .declaredCapacityParcels(entity.getDeclaredCapacityParcels())
                .badges(badges)
                .lastZoneId(entity.getLastZoneId())
                .zoneTransitionCount(entity.getZoneTransitionCount())
                .deliveredCount(entity.getDeliveredCount())
                .polVerified(entity.isPolVerified())
                .polPeerCount(entity.getPolPeerCount())
                .polVerifiedAt(entity.getPolVerifiedAt())
                .didIdentifier(entity.getDidIdentifier())
                .didIssuer(entity.getDidIssuer())
                .didVerifiedAt(entity.getDidVerifiedAt())
                .beaconActive(entity.isBeaconActive())
                .beaconMessage(entity.getBeaconMessage())
                .beaconExpiresAt(entity.getBeaconExpiresAt())
                .beaconRadiusKm(entity.getBeaconRadiusKm())
                .lastSeenAt(entity.getLastSeenAt())
                .displayName(entity.getDisplayName())
                .projected(entity.isProjected())
                .locationSharing(entity.getLocationSharing() == null ? LocationSharing.OFF
                        : LocationSharing.valueOf(entity.getLocationSharing()))
                .hiddenByAdmin(entity.isHiddenByAdmin())
                .hiddenByStanding(entity.isHiddenByStanding())
                .kernelOrganizationId(entity.getKernelOrganizationId())
                .kernelAgencyId(entity.getKernelAgencyId())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
