package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.RelayPointUpdateRequest;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.RelayExpectedParcelView;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.RelayPointPublicView;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayAutoApproval;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayPointAccessGuard;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayPointDirectoryService;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.relaypoint.RelayPointStatus;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.GofpRelayPointUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * REST controller for GofpRelayPoint profile management.
 *
 * Base path: /api/v1/gofp/relay-point-profiles
 *
 * <p>Access (see {@link RelayPointAccessGuard}): a relay point is managed by its owner (the caller's
 * freelancer profile) or by staff; approval and deletion are staff-only; a relay point created by its
 * owner starts pending. Senders read approved relay points through a public view that carries no
 * owner identity or contact.
 *
 * @author François-Charles ATANGA
 */
@RestController
@RequestMapping("/api/v1/gofp/relay-point-profiles")
@RequiredArgsConstructor
public class GofpRelayPointProfileController {

    private final GofpRelayPointUseCase relayPointUseCase;
    private final RelayPointAccessGuard guard;
    private final RelayPointDirectoryService directory;
    private final com.yowyob.tiibntick.core.gofreelancer.application.service.RelayPointTeamService team;
    /** Lot C-57 — manual approval suspended: an owner's PENDING relay point is approved at once. */
    private RelayAutoApproval autoApproval;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setAutoApproval(RelayAutoApproval autoApproval) {
        this.autoApproval = autoApproval;
    }

    private Mono<GofpRelayPoint> afterOwnerWrite(GofpRelayPoint saved, TntSecurityContext ctx) {
        return autoApproval == null || RelayPointAccessGuard.isStaff(ctx) ? Mono.just(saved) : autoApproval.afterOwnerWrite(saved);
    }

    /** The owner role of the network, granted when the owner saves his point (idempotent, best-effort, staff excepted). */
    private Mono<GofpRelayPoint> ownerRole(GofpRelayPoint saved, TntSecurityContext ctx) {
        return RelayPointAccessGuard.isStaff(ctx) ? Mono.just(saved) : team.ensureOwnerRole(ctx, saved).thenReturn(saved);
    }

    @PostMapping
    public Mono<ResponseEntity<GofpRelayPoint>> createOrUpdate(
            @RequestBody GofpRelayPoint relayPoint,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return guard.prepareWrite(relayPoint, ctx)
                .flatMap(relayPointUseCase::createOrUpdate)
                .flatMap(saved -> afterOwnerWrite(saved, ctx))
                .flatMap(saved -> ownerRole(saved, ctx))
                .map(saved -> ResponseEntity.status(HttpStatus.CREATED).body(saved))
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.badRequest().build()));
    }

    // ── The caller's own relay point ──────────────────────────────────────

    /** The caller's current relay point (the one of the token's aid, else the most recent), 404 when none. */
    @GetMapping("/mine")
    public Mono<ResponseEntity<GofpRelayPoint>> getMine(@CurrentUser(required = false) TntSecurityContext ctx) {
        // D-415: a member whose role does not read the point (a driver) gets the reduced card instead of a 403
        return guard.currentRelayPoint(ctx)
                .flatMap(rp -> guard.authorityOn(rp, ctx).flatMap(a -> a.staff() || a.owner() || !a.held().isEmpty()
                        ? (a.hasPermission("relay-point", "read") ? directory.withOccupancy(rp) : Mono.just(rp))
                        : Mono.<GofpRelayPoint>error(new org.springframework.security.access.AccessDeniedException(
                                "Your role does not allow this on this relay point"))))
                .flatMap(rp -> guard.withCallerRole(rp, ctx))
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    /**
     * D-225: every relay point of the caller (an owner can have several, one per Kernel agency), most recent first. D-414:
     * each one says what the caller is on it ({@code callerOwner}, {@code callerRoles}), so a list can show the role per point.
     */
    @GetMapping("/mine/all")
    public Flux<GofpRelayPoint> getAllMine(@CurrentUser(required = false) TntSecurityContext ctx) {
        return guard.myRelayPoints(ctx)
                .concatMap(rp -> guard.authorityOn(rp, ctx)
                        .flatMap(a -> a.hasPermission("relay-point", "read") ? directory.withOccupancy(rp) : Mono.just(rp)))
                .concatMap(rp -> guard.withCallerRole(rp, ctx));
    }

    /** Creates (pending) or updates the caller's own relay point; the owner is always the caller. */
    @PutMapping("/mine")
    public Mono<ResponseEntity<GofpRelayPoint>> upsertMine(
            @RequestBody GofpRelayPoint relayPoint,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return guard.prepareMine(relayPoint, ctx)
                .flatMap(relayPointUseCase::createOrUpdate)
                .flatMap(saved -> afterOwnerWrite(saved, ctx))
                .flatMap(saved -> ownerRole(saved, ctx))
                .flatMap(directory::withOccupancy)
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.badRequest().build()));
    }

    /** Parcels the caller's relay point should receive and has not received yet. */
    @GetMapping("/mine/expected-parcels")
    public Flux<RelayExpectedParcelView> getMyExpectedParcels(@CurrentUser(required = false) TntSecurityContext ctx) {
        return guard.currentWith(ctx, a -> a.hasPermission("relay-point", "read")).flatMapMany(directory::expectedParcels);
    }

    // ── Reads ─────────────────────────────────────────────────────────────

    @GetMapping("/{id}")
    public Mono<ResponseEntity<GofpRelayPoint>> getById(
            @PathVariable UUID id,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return guard.requireOnPoint(id, ctx, a -> a.hasPermission("relay-point", "read"))
                .flatMap(rp -> relayPointUseCase.findById(rp.getId()))
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    @GetMapping("/by-core-relay-point/{coreRelayPointId}")
    public Mono<ResponseEntity<GofpRelayPoint>> getByCoreRelayPointId(
            @PathVariable UUID coreRelayPointId,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return guard.requireOnPoint(coreRelayPointId, ctx, a -> a.hasPermission("relay-point", "read"))
                .flatMap(rp -> relayPointUseCase.findByCoreRelayPointId(rp.getCoreRelayPointId()))
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    @GetMapping("/by-freelancer/{coreFreelancerId}")
    public Flux<GofpRelayPoint> getByFreelancer(
            @PathVariable UUID coreFreelancerId,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        if (RelayPointAccessGuard.isStaff(ctx)) {
            return relayPointUseCase.findByFreelancer(coreFreelancerId);
        }
        return guard.myRelayPoints(ctx)
                .filter(rp -> coreFreelancerId.equals(rp.getCoreFreelancerId()))
                .flatMap(rp -> relayPointUseCase.findById(rp.getId()));
    }

    /** Every relay point, whatever its status: staff only. */
    @GetMapping
    public Flux<GofpRelayPoint> getAll(@CurrentUser(required = false) TntSecurityContext ctx) {
        return guard.requireStaff(ctx).thenMany(Flux.defer(relayPointUseCase::findAll));
    }

    /**
     * Approved and active relay points, as a sender sees them (no owner identity or contact).
     * Lot C-59: a relay point whose declared parcel capacity is used up is left out until a parcel
     * is collected; one without a declared capacity is always listed.
     */
    @GetMapping("/active-approved")
    public Flux<RelayPointPublicView> getActiveApproved() {
        return directory.publicViews(directory.available(relayPointUseCase.findActiveApproved()));
    }

    /**
     * D-226: relay points that accept deposits near a position, nearest first, with their straight-line distance.
     * {@code radiusKm} 10 and {@code limit} 20 by default (200 and 50 at most).
     */
    @GetMapping("/nearby")
    public Flux<com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.NearbyRelayPointView> getNearby(
            @RequestParam double lat, @RequestParam double lon,
            @RequestParam(defaultValue = "10") double radiusKm, @RequestParam(defaultValue = "20") int limit,
            org.springframework.http.server.reactive.ServerHttpRequest request) {
        if (!nearbyAllowed(request)) {
            return Flux.error(new com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException(
                    org.springframework.http.HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED",
                    "Trop de recherches de points relais, réessayez dans une minute"));
        }
        return directory.nearby(relayPointUseCase.findActiveApprovedForSearch(), lat, lon, radiusKm, limit);
    }

    /**
     * D-402: this search is open to visitors (the public "find a relay point" page), so a client address cannot send more
     * than {@code per-minute} of them (per instance, expiring counters). The address is the first {@code X-Forwarded-For}
     * entry when a proxy is in front, else the socket address; an unknown address is not counted.
     */
    private final com.yowyob.tiibntick.common.ratelimit.InMemoryRateLimiter nearbyLimiter =
            new com.yowyob.tiibntick.common.ratelimit.InMemoryRateLimiter();

    @org.springframework.beans.factory.annotation.Value("${tnt.gofp.relay-nearby.per-minute:300}")
    private int nearbyPerMinute = 300;

    boolean nearbyAllowed(org.springframework.http.server.reactive.ServerHttpRequest request) {
        String forwarded = request.getHeaders().getFirst("X-Forwarded-For");
        String client = forwarded != null && !forwarded.isBlank() ? forwarded.split(",")[0].trim()
                : request.getRemoteAddress() != null && request.getRemoteAddress().getAddress() != null
                        ? request.getRemoteAddress().getAddress().getHostAddress() : null;
        return client == null || nearbyLimiter.tryAcquireNow("gofp-relay-nearby", client, nearbyPerMinute,
                java.time.Duration.ofMinutes(1));
    }

    /** Relay points by status (e.g. pending ones awaiting approval): staff only. */
    @GetMapping("/by-status/{status}")
    public Flux<GofpRelayPoint> getByStatus(
            @PathVariable RelayPointStatus status,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return guard.requireStaff(ctx).thenMany(Flux.defer(() -> relayPointUseCase.findByStatus(status)));
    }

    // ── Writes ────────────────────────────────────────────────────────────

    /**
     * Approval, rejection, suspension, reactivation: permission {@code gofp-admin:manage} like the admin routes
     * {@code /suspend} and {@code /activate} (D-142), through the approval machine and the core hub (D-138, D-139).
     * 200 with the relay point (also when it already has that status), 403 without the permission, 404 unknown relay
     * point, 409 transition refused, 400 REVOKED (use the revoke route, which requires a reason).
     * Optional {@code reason} (the motive told to the operator on a {@code REJECTED}) and {@code loginUrl}.
     */
    @PatchMapping("/{id}/status")
    @com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission(resource = "gofp-admin", action = "manage")
    public Mono<ResponseEntity<GofpRelayPoint>> updateStatus(
            @PathVariable UUID id,
            @RequestParam RelayPointStatus status,
            @RequestParam(required = false) String reason,
            @RequestParam(required = false) String loginUrl) {
        return Mono.defer(() -> relayPointUseCase.updateStatus(id, status, reason, loginUrl))
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(e.getMessage() != null && e.getMessage().contains("not found")
                                ? ResponseEntity.notFound().<GofpRelayPoint>build()
                                : ResponseEntity.badRequest().<GofpRelayPoint>build()));
    }

    /** The owner may open or pause their relay point; it is listed to senders only once approved. */
    @PatchMapping("/{id}/active")
    public Mono<ResponseEntity<GofpRelayPoint>> setActive(
            @PathVariable UUID id,
            @RequestParam Boolean active,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return guard.requireOnPoint(id, ctx, a -> a.hasPermission("relay-point", "manage"))
                .flatMap(rp -> relayPointUseCase.setActive(rp.getId(), active))
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    /**
     * Re-syncs denormalised owner contact fields (phone, email, name)
     * from GofpFreelancer/GofpUser. Call after owner profile update.
     */
    @PostMapping("/by-core-relay-point/{coreRelayPointId}/sync-owner-contact")
    public Mono<ResponseEntity<GofpRelayPoint>> syncOwnerContact(
            @PathVariable UUID coreRelayPointId,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return guard.requireOwnerOrStaff(coreRelayPointId, ctx)
                .flatMap(rp -> relayPointUseCase.syncOwnerContact(rp.getCoreRelayPointId()))
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    /** Deletion: staff only. */
    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<Void>> delete(
            @PathVariable UUID id,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return guard.requireStaff(ctx)
                .then(Mono.defer(() -> relayPointUseCase.delete(id)))
                .then(Mono.just(ResponseEntity.noContent().<Void>build()));
    }

    /**
     * Updates the storage space dimensions for a relay point (its owner or staff).
     *
     * <p>Only the dimension fields of {@link RelayPointUpdateRequest} are applied here.
     * The relay point is fetched first so no other fields are overwritten.
     *
     * <p>Example request body:
     * <pre>{"storageLength": 10, "storageWidth": 5, "storageHeight": 3, "storageDimensionUnit": "m"}</pre>
     */
    @PatchMapping("/{id}/storage")
    public Mono<ResponseEntity<GofpRelayPoint>> updateStorage(
            @PathVariable UUID id,
            @Valid @RequestBody RelayPointUpdateRequest request,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return guard.requireOnPoint(id, ctx, a -> a.hasPermission("relay-point", "manage"))
                .flatMap(owned -> relayPointUseCase.findById(owned.getId()))
                .flatMap(rp -> {
                    if (request.getStorageLength() != null)        rp.setStorageLength(request.getStorageLength());
                    if (request.getStorageWidth() != null)         rp.setStorageWidth(request.getStorageWidth());
                    if (request.getStorageHeight() != null)        rp.setStorageHeight(request.getStorageHeight());
                    if (request.getStorageDimensionUnit() != null) rp.setStorageDimensionUnit(request.getStorageDimensionUnit());
                    if (request.getStorageDays() != null)          rp.setStorageDays(request.getStorageDays());
                    return relayPointUseCase.createOrUpdate(rp);
                })
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }

    /**
     * Returns active/approved relay points that have enough remaining storage
     * capacity to accept a packet of the given volume, as a sender sees them.
     *
     * @param packetVolumeM3 volume of the parcel in m³ (e.g. 0.027 for a 30x30x30 cm box)
     */
    @GetMapping("/available")
    public Flux<RelayPointPublicView> getAvailableForPacket(
            @RequestParam double packetVolumeM3) {
        return directory.publicViews(relayPointUseCase.findWithSufficientCapacity(packetVolumeM3));
    }
}
