package com.yowyob.tiibntick.core.linkback.domain.model;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.domain.exception.NetworkNodeDomainException;
import lombok.Builder;
import lombok.Getter;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Link-specific extension over an existing tnt-actor-core/tnt-organization-core
 * actor or organization: trust score, gamification, Proof-of-Location, DID
 * identifier, beacon broadcasting, and community-governance participation.
 *
 * <p>{@code refId} is a pure integration key (no join) — mirrors the convention
 * already used by tnt-delivery-core's {@code Delivery.assignedFreelancerOrgId}.
 * Profile data (name, vehicle, contact, capacity, rating, badges owned by
 * tnt-actor-core...) is never duplicated here; it stays owned by
 * tnt-actor-core / tnt-organization-core and is composed at query time (see
 * {@code GetNetworkNodeProfileUseCase}), not stored redundantly.
 *
 * <p><b>Honesty notes on what's real vs. simplified here</b> (no field is
 * fabricated data — every one is either genuine input or a deterministic
 * derivation of genuine input):
 * <ul>
 *   <li>{@code pol*} (Proof-of-Location) is a presence-count heuristic
 *       (peer count reported by the client at location-update time), not a
 *       cryptographic proof — there is no PoL verification protocol in the
 *       platform today.</li>
 *   <li>{@code did*} is a real, stable identifier string
 *       ({@code did:tnt:link:<nodeId>}) with no blockchain-backed
 *       verifiable-credential issuance behind it — building that is a
 *       separate subsystem, out of scope here.</li>
 *   <li>{@code badges} are Link's own catalog, computed from this node's own
 *       stored metrics (trust, community score, node age, zone transitions)
 *       — distinct from tnt-actor-core's generic {@code Badge} concept,
 *       which is about a different set of platform-wide achievements.</li>
 *   <li>{@code zoneTransitionCount} counts DAO-zone changes as a proxy for
 *       "explorer" behaviour — it is not a full distinct-zones-visited
 *       history (that would need its own table); a real, monotonic, honest
 *       metric, just a simplified one.</li>
 * </ul>
 *
 * @author Dilane PAFE
 */
@Getter
@Builder(toBuilder = true)
public class NetworkNode {

    private static final double TRUSTED_REPORTER_THRESHOLD = 5.0;
    private static final double COMMUNITY_PILLAR_THRESHOLD = 10.0;
    private static final int SUPER_DELIVERER_POINTS_THRESHOLD = 50;
    private static final long VETERAN_AGE_DAYS = 180;
    private static final int EXPLORER_ZONE_TRANSITIONS_THRESHOLD = 10;

    private final UUID id;
    private final UUID tenantId;
    private final NodeRefType refType;
    private final UUID refId;
    private NodeStatus status;
    private double trustScore;
    private int gamificationLevel;
    private double communityScore;
    private GeoPoint lastKnownLocation;
    private Double heading;

    private String description;
    private String declaredZoneName;
    private String declaredCity;
    private Integer declaredCapacityParcels;

    @Builder.Default
    private Set<String> badges = new HashSet<>();

    private UUID lastZoneId;
    private int zoneTransitionCount;

    /** Parcels this courier delivered and whose hand-over was verified in place (D-247). */
    private int deliveredCount;

    private boolean polVerified;
    private int polPeerCount;
    private Instant polVerifiedAt;

    private final String didIdentifier;
    private final String didIssuer;
    private final Instant didVerifiedAt;

    private boolean beaconActive;
    private String beaconMessage;
    private Instant beaconExpiresAt;
    private Double beaconRadiusKm;

    private Instant lastSeenAt;
    private String displayName;
    private boolean projected;

    @Builder.Default
    private LocationSharing locationSharing = LocationSharing.OFF;
    private boolean hiddenByAdmin;
    /** The owner's account is suspended or banned (LA-3): hidden from everybody else, until the sanction is lifted. */
    private boolean hiddenByStanding;
    /** Kernel organization / agency under which the owner last opened Link (from their token); null when never claimed. */
    private UUID kernelOrganizationId;
    private UUID kernelAgencyId;

    private final Instant createdAt;
    private Instant updatedAt;

    /** A moving node whose last signal is older than this is shown offline, whatever its stored status. */
    public static final Duration STALE_AFTER = Duration.ofMinutes(15);

    /**
     * Creates a node for an actor or a place the platform already knows about. Unlike
     * {@link #register}, nobody asked for it: it is derived from existing data (D-239).
     */
    public static NetworkNode project(UUID tenantId, NodeRefType refType, UUID refId, String displayName,
                                      GeoPoint location, NodeStatus status, Integer capacity) {
        NetworkNode node = register(tenantId, refType, refId, null, null, null, capacity);
        node.projected = true;
        node.locationSharing = refType.isFixedPlace() ? LocationSharing.EXACT : LocationSharing.OFF;
        node.displayName = displayName;
        node.status = status == null ? NodeStatus.OFFLINE : status;
        if (location != null) {
            node.lastKnownLocation = location;
            node.lastSeenAt = node.createdAt;
        }
        return node;
    }

    /** Whether other people can see this node on the map at all (the owner always does). */
    public boolean isOnTheMapForOthers() {
        return !hiddenByStanding && isOnTheMapIgnoringStanding();
    }

    /**
     * Whether the node would be on the map for others if its owner's account were in good standing: what a sanction
     * takes away, or what its lifting gives back.
     */
    public boolean isOnTheMapIgnoringStanding() {
        if (hiddenByAdmin) {
            return false;
        }
        return refType.isFixedPlace() || locationSharing != LocationSharing.OFF;
    }

    public boolean isOwnedBy(UUID actorId) {
        return actorId != null && actorId.equals(refId);
    }

    /** A copy showing another position (and heading): what a viewer who may not see the exact one gets. */
    public NetworkNode withLocation(GeoPoint location, Double newHeading) {
        return toBuilder().lastKnownLocation(location).heading(newHeading).build();
    }

    public void shareLocation(LocationSharing sharing) {
        if (sharing == null) {
            throw new NetworkNodeDomainException("A sharing mode is required");
        }
        if (refType.isFixedPlace()) {
            throw new NetworkNodeDomainException("A fixed place is always on the map: it has no position to hide");
        }
        this.locationSharing = sharing;
        this.updatedAt = Instant.now();
    }

    /**
     * Records the Kernel organization and agency the owner is working under. Only a non-null id replaces the stored
     * one (a session without an agency does not erase the agency known before). Returns whether anything changed.
     */
    public boolean claimKernelContext(UUID organizationId, UUID agencyId) {
        boolean changed = false;
        if (organizationId != null && !organizationId.equals(kernelOrganizationId)) {
            kernelOrganizationId = organizationId;
            changed = true;
        }
        if (agencyId != null && !agencyId.equals(kernelAgencyId)) {
            kernelAgencyId = agencyId;
            changed = true;
        }
        if (changed) {
            this.updatedAt = Instant.now();
        }
        return changed;
    }

    public boolean isInKernelContext(KernelScope scope, UUID contextId) {
        if (contextId == null) {
            return false;
        }
        return contextId.equals(scope == KernelScope.AGENCY ? kernelAgencyId : kernelOrganizationId);
    }

    public void hideByStanding(boolean hidden) {
        this.hiddenByStanding = hidden;
        this.updatedAt = Instant.now();
    }

    public void hideByAdmin(boolean hidden) {
        this.hiddenByAdmin = hidden;
        this.updatedAt = Instant.now();
    }

    /** A fresh position signal: moves the node and records that it was seen just now. */
    public void markSeen(GeoPoint location, Instant seenAt) {
        if (location == null) {
            throw new NetworkNodeDomainException("Location cannot be null");
        }
        this.lastKnownLocation = location;
        this.lastSeenAt = seenAt == null ? Instant.now() : seenAt;
        this.updatedAt = Instant.now();
    }

    public void markSeen(GeoPoint location, Double newHeading, Instant seenAt) {
        markSeen(location, seenAt);
        if (newHeading != null) {
            this.heading = newHeading;
        }
    }

    public void renameTo(String name) {
        if (name != null && !name.isBlank()) {
            this.displayName = name.trim();
            this.updatedAt = Instant.now();
        }
    }

    /**
     * The status shown to other people: a moving node (deliverer, freelancer, client) that has
     * not sent a position for {@link #STALE_AFTER} is offline, even if it never said goodbye.
     * A fixed place keeps its stored status (open, busy, closed).
     */
    public NodeStatus effectiveStatus(Instant now) {
        if (status == NodeStatus.OFFLINE || refType.isFixedPlace()) {
            return status;
        }
        if (lastSeenAt == null || Duration.between(lastSeenAt, now).compareTo(STALE_AFTER) > 0) {
            return NodeStatus.OFFLINE;
        }
        return status;
    }

    public static NetworkNode register(UUID tenantId, NodeRefType refType, UUID refId,
                                        String description, String declaredZoneName,
                                        String declaredCity, Integer declaredCapacityParcels) {
        if (refType == null || refId == null) {
            throw new NetworkNodeDomainException("A network node requires a refType and refId");
        }
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        return NetworkNode.builder()
                .id(id)
                .tenantId(tenantId)
                .refType(refType)
                .refId(refId)
                .status(NodeStatus.OFFLINE)
                .trustScore(0.0)
                .gamificationLevel(1)
                .communityScore(0.0)
                .description(description)
                .declaredZoneName(declaredZoneName)
                .declaredCity(declaredCity)
                .declaredCapacityParcels(declaredCapacityParcels)
                .badges(new HashSet<>())
                .zoneTransitionCount(0)
                .deliveredCount(0)
                .polVerified(false)
                .polPeerCount(0)
                .locationSharing(LocationSharing.APPROXIMATE)
                .didIdentifier("did:tnt:link:" + id)
                .didIssuer("TiiBnTick Link")
                .didVerifiedAt(now)
                .beaconActive(false)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    public void updateStatus(NodeStatus newStatus) {
        if (newStatus == null) {
            throw new NetworkNodeDomainException("Status cannot be null");
        }
        this.status = newStatus;
        this.updatedAt = Instant.now();
    }

    public void updateLocation(GeoPoint location, Double heading) {
        if (location == null) {
            throw new NetworkNodeDomainException("Location cannot be null");
        }
        this.lastKnownLocation = location;
        this.heading = heading;
        this.updatedAt = Instant.now();
    }

    /**
     * Records a presence-count Proof-of-Location signal supplied by the client
     * at location-update time. Not a cryptographic proof — see class javadoc.
     */
    public void recordProofOfLocation(int peerCount) {
        this.polPeerCount = Math.max(0, peerCount);
        this.polVerified = this.polPeerCount >= 1;
        this.polVerifiedAt = Instant.now();
    }

    /** Increments the zone-transition counter when the containing DAO zone changes. */
    public void recordZoneTransition(UUID zoneId) {
        if (zoneId != null && !zoneId.equals(this.lastZoneId)) {
            this.zoneTransitionCount++;
            this.lastZoneId = zoneId;
            this.updatedAt = Instant.now();
        }
    }

    public void activateBeacon(String message, double radiusKm, Duration duration) {
        if (radiusKm <= 0) {
            throw new NetworkNodeDomainException("Beacon radius must be positive");
        }
        this.beaconActive = true;
        this.beaconMessage = message;
        this.beaconRadiusKm = radiusKm;
        this.beaconExpiresAt = Instant.now().plus(duration);
        this.updatedAt = Instant.now();
    }

    public void deactivateBeacon() {
        this.beaconActive = false;
        this.beaconMessage = null;
        this.beaconExpiresAt = null;
        this.beaconRadiusKm = null;
        this.updatedAt = Instant.now();
    }

    /** Whether the beacon is active AND not expired — expiry is checked here, not just at activation. */
    public boolean isBeaconCurrentlyActive() {
        return beaconActive && beaconExpiresAt != null && beaconExpiresAt.isAfter(Instant.now());
    }

    /**
     * Adjusts trust score in response to a community-validated action
     * (e.g. a reported alert getting confirmed by others). Never goes below zero.
     */
    public void earnTrust(double delta) {
        this.trustScore = Math.max(0, this.trustScore + delta);
        this.updatedAt = Instant.now();
    }

    /** Adjusts community-governance participation score (e.g. an authored proposal getting approved). */
    public void earnCommunityScore(double delta) {
        this.communityScore = Math.max(0, this.communityScore + delta);
        this.updatedAt = Instant.now();
    }

    /**
     * Adjusts the gamification score. Currently a raw accumulating point total
     * (never below 1) rather than a discretized tier — deriving badge tiers
     * from thresholds is done at query time (see BFF's
     * {@code NetworkNodeAggregationService.toGamificationLevel}), not stored here.
     */
    public void awardPoints(int delta) {
        this.gamificationLevel = Math.max(1, this.gamificationLevel + delta);
        this.updatedAt = Instant.now();
    }

    /**
     * Recomputes {@link #badges} from this node's current stored metrics.
     * Call after any state change that could affect badge eligibility
     * (trust/points/community-score updates, zone transitions).
     */
    public void refreshBadges() {
        Set<String> earned = new HashSet<>();
        if (trustScore >= TRUSTED_REPORTER_THRESHOLD) {
            earned.add("TRUSTED_REPORTER");
        }
        if (communityScore >= COMMUNITY_PILLAR_THRESHOLD) {
            earned.add("COMMUNITY_PILLAR");
        }
        if (gamificationLevel >= SUPER_DELIVERER_POINTS_THRESHOLD) {
            earned.add("SUPER_DELIVERER");
        }
        if (Duration.between(createdAt, Instant.now()).toDays() >= VETERAN_AGE_DAYS) {
            earned.add("VETERAN");
        }
        if (zoneTransitionCount >= EXPLORER_ZONE_TRANSITIONS_THRESHOLD) {
            earned.add("EXPLORER");
        }
        if (refType == NodeRefType.DELIVERER || refType == NodeRefType.FREELANCER) {
            // The same NEW / CONFIRMED / LOYAL rule as the courier card in Go (one definition for TiiBnTick).
            String tier = com.yowyob.tiibntick.common.reputation.CourierTier.badge(deliveredCount, createdAt,
                    com.yowyob.tiibntick.common.reputation.CourierTier.Thresholds.DEFAULTS, Instant.now());
            if (tier != null) {
                earned.add(tier);
            }
        }
        this.badges = earned;
    }

    /**
     * A delivery of this courier whose hand-over was checked in place: it counts for the experience badge and earns
     * trust and points. An unverified one is not recorded here.
     */
    public void recordVerifiedDelivery(double trustDelta, int points) {
        this.deliveredCount++;
        earnTrust(trustDelta);
        awardPoints(points);
        refreshBadges();
    }

    public boolean isSuperDeliverer() {
        return badges.contains("SUPER_DELIVERER");
    }

    public boolean isVeteran() {
        return badges.contains("VETERAN");
    }

    public boolean isExplorer() {
        return badges.contains("EXPLORER");
    }
}
