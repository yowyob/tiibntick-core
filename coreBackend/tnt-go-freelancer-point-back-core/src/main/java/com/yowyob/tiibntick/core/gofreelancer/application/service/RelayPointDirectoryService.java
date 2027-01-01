package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.RelayExpectedParcelView;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.RelayPointPublicView;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.entity.AddressEntity;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.AddressReactiveRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IAnnouncementRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IRelayHubPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.RelayDepositRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.Announcement;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayDeposit;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.deliveryNeed.DeliveryNeedStatus;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.logistics.RelayDepositStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Read models around relay points: the public view a sender chooses from, and the parcels a relay
 * point owner should receive.
 */
@Service
@RequiredArgsConstructor
public class RelayPointDirectoryService {

    private final AddressReactiveRepository addresses;
    private final IDeliveryNeedRepository deliveryNeeds;
    private final RelayDepositRepository deposits;
    private final IAnnouncementRepository announcements;
    /** Lot C-59s — the core hub carries the capacity and the parcels held (D-185). */
    private final IRelayHubPort relayHubs;
    /** D-403: the pictures of the relay points (absent in the narrow tests: no picture then). */
    private RelayPointPhotoService photos;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setPhotos(RelayPointPhotoService photos) {
        this.photos = photos;
    }

    /** D-403: gives each view the pictures of its relay point, read in one go. */
    private Mono<List<RelayPointPublicView>> withPhotos(List<RelayPointPublicView> views) {
        if (photos == null || views.isEmpty()) {
            return Mono.just(views);
        }
        return photos.photosOf(views.stream().map(RelayPointPublicView::coreRelayPointId).toList())
                .map(byHub -> views.stream()
                        .map(v -> v.coreRelayPointId() == null || !byHub.containsKey(v.coreRelayPointId())
                                ? v : v.withPhotos(byHub.get(v.coreRelayPointId())))
                        .toList());
    }

    /**
     * Lot C-59 — sets {@code parcelsHeld} and {@code freePlaces} on the relay point, derived on every read, never
     * stored. Lot C-59s: both are read from the relay's core hub (its occupancy and {@code capacitySlots}), the very
     * figures that make the hub refuse a deposit when full (D-185) — one truth, whether or not the relay declared a
     * {@code parcelCapacity} (an undeclared one has the default capacity of its hub). No hub found (not approved yet,
     * or geo unreachable): both stay {@code null} and the relay point is never hidden for being full.
     */
    public Mono<GofpRelayPoint> withOccupancy(GofpRelayPoint rp) {
        // The hub is read by its own id, in whatever tenant it was provisioned (D-424): asking for the platform tenant only
        // made every relay whose hub was created under another tenant disappear from the public search.
        rp.setParcelsHeld(null);
        rp.setFreePlaces(null);
        if (rp.getCoreRelayPointId() == null || relayHubs == null) {
            return Mono.just(rp);
        }
        return relayHubs.findHub(rp.getCoreRelayPointId(), null)
                .map(hub -> {
                    rp.setParcelsHeld((long) hub.currentOccupancy());
                    rp.setFreePlaces((long) hub.availableSlots());
                    return rp;
                })
                .onErrorResume(e -> Mono.empty())
                .defaultIfEmpty(rp);
    }

    /**
     * Lot C-59s — the capacity that applies: the hub's (held + free) when it is known, else the declared one. They
     * differ for a relay approved before D-185 that has not sent a {@code parcelCapacity} yet (hub unchanged).
     */
    public static Integer effectiveCapacity(GofpRelayPoint rp) {
        if (rp.getParcelsHeld() != null && rp.getFreePlaces() != null) {
            return (int) (rp.getParcelsHeld() + rp.getFreePlaces());
        }
        return rp.getParcelCapacity();
    }

    /** A relay point whose hub has no free place left. */
    public static boolean isFull(GofpRelayPoint rp) {
        return rp.getFreePlaces() != null && rp.getFreePlaces() <= 0;
    }

    /**
     * What a sender chooses from: the given relay points, read with their occupancy, minus the full ones (domain
     * type: the controller maps them to their public view).
     */
    public Flux<GofpRelayPoint> available(Flux<GofpRelayPoint> relayPoints) {
        return relayPoints.concatMap(this::withOccupancy).filter(rp -> !isFull(rp));
    }

    /** Public view: place and storage, never the owner's identity or contact. */
    public Mono<RelayPointPublicView> publicView(GofpRelayPoint rp) {
        return viewWithoutPhotos(rp).flatMap(v -> withPhotos(List.of(v)).map(l -> l.get(0)));
    }

    private Mono<RelayPointPublicView> viewWithoutPhotos(GofpRelayPoint rp) {
        Mono<GofpRelayPoint> read = rp.getFreePlaces() == null ? withOccupancy(rp) : Mono.just(rp);
        return read.flatMap(this::withAddress).map(t -> view(t.getT1(), t.getT2().orElse(null)));
    }

    private Mono<reactor.util.function.Tuple2<GofpRelayPoint, java.util.Optional<AddressEntity>>> withAddress(
            GofpRelayPoint rp) {
        UUID addressId = rp.getPhysicalAccessAddressId() != null
                ? rp.getPhysicalAccessAddressId() : rp.getPostalAddressId();
        Mono<AddressEntity> address = addressId == null ? Mono.empty()
                : addresses.findById(addressId).onErrorResume(e -> Mono.empty());
        return address.map(java.util.Optional::of)
                .defaultIfEmpty(java.util.Optional.empty())
                .map(a -> reactor.util.function.Tuples.of(rp, a));
    }

    /** Reads of a relay point place made at the same time by the public search (D-402). */
    static final int SEARCH_CONCURRENCY = 16;
    /** Most relay points a position is given back. */
    static final int MAX_NEARBY = 50;
    /** Widest search around a position, in kilometres. */
    static final double MAX_RADIUS_KM = 200;

    /**
     * D-226: the relay points that accept deposits, within {@code radiusKm} of a position, nearest first (straight-line
     * distance). Relay points without coordinates are left out: they cannot be placed.
     */
    public Flux<com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.NearbyRelayPointView> nearby(
            Flux<GofpRelayPoint> relayPoints, double lat, double lon, double radiusKm, int limit) {
        com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.LatLon here;
        try {
            here = new com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.LatLon(lat, lon);
        } catch (IllegalArgumentException e) {
            return Flux.error(new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, e.getMessage()));
        }
        double radius = Double.isFinite(radiusKm) && radiusKm > 0 ? Math.min(radiusKm, MAX_RADIUS_KM) : 10;
        int max = limit > 0 ? Math.min(limit, MAX_NEARBY) : 20;
        // D-402: this search is open to visitors, so it must stay cheap whatever the number of relay points. The places are
        // read first (one read each, SEARCH_CONCURRENCY at a time), the ones in range are sorted, and the hub (occupancy) is
        // read only for the nearest ones, until `max` that still have room are found (it used to read the hub and the
        // address of every relay point, one after the other).
        return relayPoints
                .flatMapSequential(this::withAddress, SEARCH_CONCURRENCY)
                .filter(t -> t.getT2().isPresent() && t.getT2().get().getLatitude() != null
                        && t.getT2().get().getLongitude() != null)
                .map(t -> reactor.util.function.Tuples.of(t.getT1(), t.getT2().get(),
                        Math.round(RouteMetricsService.haversineKm(here,
                                new com.yowyob.tiibntick.core.gofreelancer.domain.model.maps.LatLon(
                                        t.getT2().get().getLatitude(), t.getT2().get().getLongitude())) * 100.0) / 100.0))
                .filter(t -> t.getT3() <= radius)
                .sort(java.util.Comparator.comparingDouble(reactor.util.function.Tuple3::getT3))
                .concatMap(t -> proposable(t.getT1())
                        .map(rp -> new com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.NearbyRelayPointView(
                                view(rp, t.getT2()), t.getT3(), "STRAIGHT")))
                .take(max)
                .collectList()
                .flatMapMany(list -> withPhotos(list.stream().map(
                                com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.NearbyRelayPointView::relayPoint).toList())
                        .flatMapIterable(views -> {
                            List<com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.NearbyRelayPointView> out = new java.util.ArrayList<>();
                            for (int i = 0; i < list.size(); i++) {
                                out.add(new com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.NearbyRelayPointView(
                                        views.get(i), list.get(i).distanceKm(), list.get(i).distanceKind()));
                            }
                            return out;
                        }));
    }

    /**
     * A relay point that can receive a parcel now: its hub exists, is available and has a free place (the same rule
     * the relay point service applies to its own suggestions). Without a hub port (narrow tests) it is kept as it is.
     */
    private Mono<GofpRelayPoint> proposable(GofpRelayPoint rp) {
        if (relayHubs == null) return Mono.just(rp);
        if (rp.getCoreRelayPointId() == null) return Mono.empty();
        return relayHubs.findHub(rp.getCoreRelayPointId(), null)
                .filter(hub -> hub.isAvailable() && hub.availableSlots() > 0)
                .map(hub -> {
                    rp.setParcelsHeld((long) hub.currentOccupancy());
                    rp.setFreePlaces((long) hub.availableSlots());
                    return rp;
                })
                .onErrorResume(e -> Mono.empty());
    }

    public Flux<RelayPointPublicView> publicViews(Flux<GofpRelayPoint> relayPoints) {
        // D-403: the pictures of all the points are read together, not one read per point
        return relayPoints.concatMap(this::viewWithoutPhotos).collectList()
                .flatMap(this::withPhotos).flatMapMany(Flux::fromIterable);
    }

    /** Delivery needs targeting this relay point (by either of its ids), not cancelled, not yet deposited. */
    public Flux<RelayExpectedParcelView> expectedParcels(GofpRelayPoint rp) {
        return notYetDeposited(rp).concatMap(this::toExpected);
    }

    /** The delivery needs behind {@link #expectedParcels}: cancelled and already deposited ones left out. */
    public Flux<DeliveryNeed> notYetDeposited(GofpRelayPoint rp) {
        Set<UUID> ids = new LinkedHashSet<>();
        if (rp.getId() != null) ids.add(rp.getId());
        if (rp.getCoreRelayPointId() != null) ids.add(rp.getCoreRelayPointId());
        if (ids.isEmpty()) return Flux.empty();
        return deposits.findByRelayPointId(rp.getCoreRelayPointId())
                .map(RelayDeposit::getPacketId)
                .collect(java.util.stream.Collectors.toSet())
                .flatMapMany(deposited -> deliveryNeeds.findAllByTargetRelayPointIdIn(ids)
                        .filter(n -> n.getStatus() != DeliveryNeedStatus.CANCELLED)
                        .filter(n -> !deposited.contains(n.getId())));
    }

    private Mono<RelayExpectedParcelView> toExpected(DeliveryNeed need) {
        return announcements.findByDeliveryNeedId(need.getId())
                .onErrorResume(e -> Mono.empty())
                .map(a -> expected(need, a))
                .defaultIfEmpty(expected(need, null));
    }

    /** How the recipient can be reached, without the contact: an account, a given contact, or nobody. */
    static String contactStatus(DeliveryNeed n) {
        if (n.getRecipientUserId() != null) {
            return RelayExpectedParcelView.CONTACT_ACCOUNT;
        }
        boolean given = (n.getRecipientEmail() != null && !n.getRecipientEmail().isBlank())
                || (n.getRecipientPhone() != null && !n.getRecipientPhone().isBlank());
        return given ? RelayExpectedParcelView.CONTACT_GIVEN : RelayExpectedParcelView.CONTACT_NONE;
    }

    private static RelayExpectedParcelView expected(DeliveryNeed n, Announcement a) {
        return new RelayExpectedParcelView(n.getId(), n.getDeliveryId(), n.getTitle(),
                n.getStatus() != null ? n.getStatus().name() : null,
                a != null ? a.getRecipientFirstName() : null,
                a != null ? a.getRecipientLastName() : null,
                n.getCreatedAt(), n.mode().name(), contactStatus(n));
    }

    private static RelayPointPublicView view(GofpRelayPoint rp, AddressEntity a) {
        return new RelayPointPublicView(rp.getId(), rp.getCoreRelayPointId(), rp.getName(), rp.getRating(),
                a != null ? a.getStreet() : null,
                a != null ? a.getQuarter() : null,
                a != null ? a.getCity() : null,
                a != null ? a.getLandmark() : null,
                a != null ? a.getLatitude() : null,
                a != null ? a.getLongitude() : null,
                rp.getStorageLength(), rp.getStorageWidth(), rp.getStorageHeight(), rp.getStorageDimensionUnit(),
                effectiveCapacity(rp), rp.getFreePlaces());
    }
}
