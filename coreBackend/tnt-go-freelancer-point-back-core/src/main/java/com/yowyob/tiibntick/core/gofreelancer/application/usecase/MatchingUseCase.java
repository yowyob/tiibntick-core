package com.yowyob.tiibntick.core.gofreelancer.application.usecase;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.kafka.TntTopics;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.FreelancerVehicleRepository;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.search.document.AnnouncementDocument;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.search.document.FreelancerDocument;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryAnnouncementPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IEventPublisherPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IFreelancerProviderPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IGeolocationPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.dto.AnnouncementSnapshot;
import com.yowyob.tiibntick.core.gofreelancer.application.service.FreelancerVehicleApplicationService;
import com.yowyob.tiibntick.core.gofreelancer.application.service.NotificationService;
import com.yowyob.tiibntick.core.gofreelancer.application.service.TenantContextHolder;
import com.yowyob.tiibntick.core.gofreelancer.application.usecase.TopsisRankingUseCase.FreelancerCandidate;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.FreelancerVehicle;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.AnnouncementStatus;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.elasticsearch.core.geo.GeoPoint;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Matching service — Layer 6 (tnt-go-freelancer-point-back-core).
 *
 * <p>Consumes delivery-core announcement published events, ranks freelancers with TOPSIS,
 * notifies ranked candidates, and publishes the ranked list.
 *
 * <p>Depends only on {@link IDeliveryAnnouncementPort} and its
 * {@link AnnouncementSnapshot} read model — never on {@code tnt-delivery-core}'s own
 * {@code DeliveryAnnouncement} aggregate directly, see {@code architecture/decisions.md}
 * ADR-021.
 *
 * @author MANFOUO BRAUN
 */
@Service
@Slf4j
public class MatchingUseCase {

    private final TopsisRankingUseCase topsisRankingUseCase;
    private final IDeliveryAnnouncementPort deliveryAnnouncementPort;
    private final IGeolocationPort geolocationPort;
    private final FreelancerVehicleRepository freelancerVehicleRepository;
    private final DeliveryRepository deliveryRepository;
    private final FreelancerVehicleApplicationService vehicleApplicationService;
    private final GofpFreelancerRepository gofpFreelancerRepository;
    private final IFreelancerProviderPort freelancerProviderPort;
    private final IEventPublisherPort eventPublisherPort;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    /** Lot C-54 — loyalty of each candidate (TOPSIS C5). Optional (setter): absent, every score is 0. */
    private com.yowyob.tiibntick.core.gofreelancer.application.service.CourierCardService courierCards;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setCourierCards(com.yowyob.tiibntick.core.gofreelancer.application.service.CourierCardService courierCards) {
        this.courierCards = courierCards;
    }

    /** Lot L7 rule (spec §3.10): the listener awaits its work. Optional (setter) for slim test contexts. */
    private com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport listenerSupport =
            com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport.withDefaultTimeout();

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setListenerSupport(com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport listenerSupport) {
        if (listenerSupport != null) this.listenerSupport = listenerSupport;
    }

    private static final double INITIAL_DELTA_KM = 1.5;
    private static final double DELTA_INCREMENT_KM = 0.5;
    private static final double MAX_DELTA_KM = 10.0;

    public MatchingUseCase(
            TopsisRankingUseCase topsisRankingUseCase,
            IDeliveryAnnouncementPort deliveryAnnouncementPort,
            IGeolocationPort geolocationPort,
            FreelancerVehicleRepository freelancerVehicleRepository,
            DeliveryRepository deliveryRepository,
            FreelancerVehicleApplicationService vehicleApplicationService,
            GofpFreelancerRepository gofpFreelancerRepository,
            IFreelancerProviderPort freelancerProviderPort,
            IEventPublisherPort eventPublisherPort,
            NotificationService notificationService,
            @Qualifier("tntObjectMapper") ObjectMapper objectMapper) {
        this.topsisRankingUseCase = topsisRankingUseCase;
        this.deliveryAnnouncementPort = deliveryAnnouncementPort;
        this.geolocationPort = geolocationPort;
        this.freelancerVehicleRepository = freelancerVehicleRepository;
        this.deliveryRepository = deliveryRepository;
        this.vehicleApplicationService = vehicleApplicationService;
        this.gofpFreelancerRepository = gofpFreelancerRepository;
        this.freelancerProviderPort = freelancerProviderPort;
        this.eventPublisherPort = eventPublisherPort;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    /**
     * Lot evt-l2: the matching runs once per publication, on {@code AnnouncementPublished} of the announcement topic
     * ({@code tnt.announcement.events}, key = announcement id). It used to listen to both
     * {@code tnt.delivery.announcement.published} and {@code gofp.announcement.published}, which delivery-core both
     * fed: every announcement was matched twice. Other event types of the topic, and legacy records, are ignored.
     */
    @KafkaListener(
            topics = TntTopics.ANNOUNCEMENT_EVENTS,
            groupId = "tnt-go-freelancer-core-group",
            containerFactory = "gofpJsonKafkaListenerContainerFactory")
    public void onAnnouncementEvent(org.apache.kafka.clients.consumer.ConsumerRecord<String, String> record) {
        // The raw record: the factory's JSON message converter would try to read the aggregate envelope (a JSON
        // object) into a String parameter and fail every record.
        String payload = record.value();
        if (!isAnnouncementPublished(payload)) {
            return;
        }
        UUID announcementId = extractAnnouncementId(payload);
        if (announcementId == null) {
            log.warn("[Matching] Could not extract announcementId from payload: {}", payload);
            return;
        }
        log.info("[Matching] Received AnnouncementPublished: {}", announcementId);
        // Awaited (lot L7 rule): a failure is retried, then dead-lettered on tnt.dlq instead of being lost.
        listenerSupport.await(processMatchingForAnnouncement(announcementId)
                .doOnError(e -> log.error("[Matching] Failed for announcement {}: {}",
                        announcementId, e.getMessage())));
    }

    /** @return whether the record is an {@code AnnouncementPublished} aggregate event */
    boolean isAnnouncementPublished(String payload) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            return root != null && com.yowyob.tiibntick.common.kafka.TntAggregateEvent.isAggregateEvent(root)
                    && "AnnouncementPublished".equals(root.path("eventType").asText());
        } catch (Exception e) {
            log.debug("[Matching] Not an aggregate event, ignored: {}", e.getMessage());
            return false;
        }
    }

    public Mono<Void> processMatchingForAnnouncement(UUID announcementId) {
        UUID tenantId = TenantContextHolder.platformTenant();
        return deliveryAnnouncementPort.findById(tenantId, announcementId)
                .switchIfEmpty(Mono.error(new IllegalArgumentException(
                        "Core Announcement not found: " + announcementId)))
                .flatMap(announcement -> {
                    if (announcement.status() != AnnouncementStatus.PUBLISHED) {
                        log.warn("[Matching] Announcement {} is not PUBLISHED (status={}), skipping",
                                announcementId, announcement.status());
                        return Mono.empty();
                    }
                    return runMatching(announcement, INITIAL_DELTA_KM);
                });
    }

    /** An address with no coordinates cannot be matched: said clearly, never replaced by an invented position (D-237). */
    private Mono<double[]> unlocated(AnnouncementSnapshot announcement, String which) {
        return Mono.defer(() -> {
            log.warn("[Matching] Announcement {}: the {} address has no coordinates and could not be located; "
                    + "no matching run (the sender can pick the place from the map to fix it)", announcement.id(), which);
            return Mono.empty();
        });
    }

    private Mono<Void> runMatching(AnnouncementSnapshot announcement, double delta) {
        Mono<double[]> pickupMono = announcement.pickupAddress().getCoordinates().isPresent()
                ? Mono.just(new double[]{
                announcement.pickupAddress().getCoordinates().get().getLatitude(),
                announcement.pickupAddress().getCoordinates().get().getLongitude()})
                : geolocationPort.getCoordinatesFromAddress(
                announcement.pickupAddress().toDisplayString())
                .switchIfEmpty(unlocated(announcement, "pickup"));

        Mono<double[]> deliveryMono = announcement.deliveryAddress().getCoordinates().isPresent()
                ? Mono.just(new double[]{
                announcement.deliveryAddress().getCoordinates().get().getLatitude(),
                announcement.deliveryAddress().getCoordinates().get().getLongitude()})
                : geolocationPort.getCoordinatesFromAddress(
                announcement.deliveryAddress().toDisplayString())
                .switchIfEmpty(unlocated(announcement, "delivery"));

        double packetVolumeM3 = announcement.packetVolumetricWeightDm3() / 1000.0;

        return Mono.zip(pickupMono, deliveryMono).flatMap(coords -> {
            double pickupLat = coords.getT1()[0];
            double pickupLon = coords.getT1()[1];
            double deliveryLat = coords.getT2()[0];
            double deliveryLon = coords.getT2()[1];

            double distF1F2 = TopsisRankingUseCase.haversine(
                    pickupLat, pickupLon, deliveryLat, deliveryLon);
            double dMax = distF1F2 + 2 * delta;

            log.info("[Matching] Announcement {} — delta={}km dMax={}km packetVolume={}m³",
                    announcement.id(), delta, dMax, packetVolumeM3);

            return freelancerProviderPort
                    .findActiveCandidatesNear(pickupLat, pickupLon, Math.max(dMax, delta * 2))
                    .flatMap(allCandidates -> {
                        List<FreelancerCandidate> spatialCandidates = allCandidates.stream()
                                .filter(c -> {
                                    double d1 = TopsisRankingUseCase.haversine(
                                            c.getLatitude(), c.getLongitude(), pickupLat, pickupLon);
                                    double d2 = TopsisRankingUseCase.haversine(
                                            c.getLatitude(), c.getLongitude(), deliveryLat, deliveryLon);
                                    return (d1 + d2) <= dMax;
                                })
                                .toList();

                        if (spatialCandidates.isEmpty()) {
                            if (delta < MAX_DELTA_KM) {
                                log.info("[Matching] No spatial candidates at delta={}km — expanding", delta);
                                return runMatching(announcement, delta + DELTA_INCREMENT_KM);
                            }
                            log.warn("[Matching] No candidates found up to {}km for announcement {}",
                                    MAX_DELTA_KM, announcement.id());
                            return Mono.empty();
                        }

                        return enrichWithTrunkVolume(spatialCandidates)
                                .flatMap(enriched -> {
                                    // D-191: an unknown trunk (null) is not filtered; a known one must hold the parcel
                                    List<FreelancerCandidate> volumeEligible = packetVolumeM3 <= 0
                                            ? enriched
                                            : enriched.stream()
                                            .filter(c -> TrunkVolumes.fits(c.getAvailableTrunkVolumeM3(), packetVolumeM3))
                                            .toList();

                                    if (volumeEligible.isEmpty()) {
                                        if (delta < MAX_DELTA_KM) {
                                            return runMatching(announcement, delta + DELTA_INCREMENT_KM);
                                        }
                                        return Mono.empty();
                                    }

                                    return topsisRankingUseCase
                                            .rankCandidates(volumeEligible, pickupLat, pickupLon)
                                            .flatMap(ranked -> publishAndNotify(announcement, ranked));
                                });
                    });
        });
    }

    /** D-374: how many couriers are notified of an offer. Optional (setter): absent, the default of the rules. */
    private com.yowyob.tiibntick.core.auth.application.port.out.IDeliveryOpsRulesPolicy opsRules;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setOpsRules(com.yowyob.tiibntick.core.auth.application.port.out.IDeliveryOpsRulesPolicy opsRules) {
        this.opsRules = opsRules;
    }

    /** Number of couriers notified per offer chosen by the administrator (10 by default, also when unreadable). */
    Mono<Integer> maxNotified(UUID tenantId) {
        if (opsRules == null || tenantId == null) {
            return Mono.just(com.yowyob.tiibntick.core.auth.domain.model.DeliveryOpsRules.DEFAULT_MATCHING_MAX_NOTIFIED);
        }
        return opsRules.deliveryOpsRulesOf(tenantId)
                .map(com.yowyob.tiibntick.core.auth.domain.model.DeliveryOpsRules::matchingMaxNotified)
                .defaultIfEmpty(com.yowyob.tiibntick.core.auth.domain.model.DeliveryOpsRules.DEFAULT_MATCHING_MAX_NOTIFIED)
                .onErrorReturn(com.yowyob.tiibntick.core.auth.domain.model.DeliveryOpsRules.DEFAULT_MATCHING_MAX_NOTIFIED);
    }

    /** The {@code max} best ranked candidates (highest TOPSIS score first; a missing score counts as 0). */
    static List<FreelancerCandidate> bestRanked(List<FreelancerCandidate> ranked, int max) {
        return ranked.stream()
                .sorted(java.util.Comparator.comparingDouble(
                        (FreelancerCandidate c) -> c.getTopsisScore() != null ? c.getTopsisScore() : 0.0).reversed())
                .limit(Math.max(1, max))
                .toList();
    }

    private Mono<Void> publishAndNotify(
            AnnouncementSnapshot announcement, List<FreelancerCandidate> ranked) {
        if (ranked.isEmpty()) {
            return Mono.empty();
        }
        return maxNotified(announcement.tenantId())
                .flatMap(max -> publishAndNotify(announcement, ranked, max));
    }

    private Mono<Void> publishAndNotify(
            AnnouncementSnapshot announcement, List<FreelancerCandidate> ranked, int max) {
        log.info("[Matching] {} ranked candidates for announcement {} ({} will be notified)",
                ranked.size(), announcement.id(), Math.min(ranked.size(), max));

        Map<String, Object> rankedPayload = Map.of(
                "announcementId", announcement.id().toString(),
                "tenantId", announcement.tenantId().toString(),
                "candidates", ranked.stream()
                        .map(c -> Map.of(
                                "freelancerId", c.getFreelancerId().toString(),
                                "topsisScore", c.getTopsisScore() != null ? c.getTopsisScore() : 0.0,
                                "latitude", c.getLatitude(),
                                "longitude", c.getLongitude()))
                        .toList());

        Mono<Void> publishRanked = eventPublisherPort
                .publish(TntTopics.GOFP_ANNOUNCEMENT_CANDIDATES_RANKED, rankedPayload)
                .doOnError(e -> log.warn("[Matching] Failed to publish ranked candidates: {}", e.getMessage()));

        AnnouncementDocument annDoc = AnnouncementDocument.builder()
                .id(announcement.id())
                .build();
        // D-374: only the best ranked are notified; the full ranking is still published above
        List<FreelancerDocument> freelancers = bestRanked(ranked, max).stream()
                .map(c -> FreelancerDocument.builder()
                        .id(c.getFreelancerId())
                        .personId(c.getFreelancerId())
                        .location(new GeoPoint(c.getLatitude(), c.getLongitude()))
                        .isActive(true)
                        .isAvailable(true)
                        .vehicleType(c.getVehicleType())
                        .build())
                .toList();

        Mono<Void> notify = notificationService
                .notifyEligibleFreelancers(freelancers, annDoc)
                .then()
                .doOnError(e -> log.warn("[Matching] Notification failed: {}", e.getMessage()));

        return Mono.when(publishRanked, notify);
    }

    public Mono<List<FreelancerCandidate>> processMatchingForDeliveryNeed(
            UUID deliveryNeedId,
            double pickupLat, double pickupLon,
            double deliveryLat, double deliveryLon,
            double packetVolumeM3,
            java.time.LocalDateTime pickupDeadline) {
        return processMatchingForDeliveryNeed(deliveryNeedId, pickupLat, pickupLon, deliveryLat, deliveryLon,
                packetVolumeM3, pickupDeadline, null);
    }

    /**
     * Lot C-54 — {@code requiredVehicleType} (either vocabulary; null = any): only couriers whose
     * vehicle is of that category are kept, before the radius stops growing, and TOPSIS filters on it.
     */
    public Mono<List<FreelancerCandidate>> processMatchingForDeliveryNeed(
            UUID deliveryNeedId,
            double pickupLat, double pickupLon,
            double deliveryLat, double deliveryLon,
            double packetVolumeM3,
            java.time.LocalDateTime pickupDeadline,
            String requiredVehicleType) {
        return runMatchingForNeed(
                deliveryNeedId, pickupLat, pickupLon, deliveryLat, deliveryLon,
                packetVolumeM3, pickupDeadline, requiredVehicleType, INITIAL_DELTA_KM);
    }

    private Mono<List<FreelancerCandidate>> runMatchingForNeed(
            UUID deliveryNeedId,
            double pickupLat, double pickupLon,
            double deliveryLat, double deliveryLon,
            double packetVolumeM3,
            java.time.LocalDateTime pickupDeadline,
            String requiredVehicleType,
            double delta) {
        com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.vehicle.VehicleCategory required =
                com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.vehicle.VehicleCategory
                        .parse(requiredVehicleType);

        double distF1F2 = TopsisRankingUseCase.haversine(pickupLat, pickupLon, deliveryLat, deliveryLon);
        double dMax = distF1F2 + 2 * delta;

        return freelancerProviderPort
                .findActiveCandidatesNear(pickupLat, pickupLon, Math.max(dMax, delta * 2))
                .flatMap(allCandidates -> {
                    List<FreelancerCandidate> spatialCandidates = allCandidates.stream()
                            .filter(c -> {
                                double d1 = TopsisRankingUseCase.haversine(
                                        c.getLatitude(), c.getLongitude(), pickupLat, pickupLon);
                                double d2 = TopsisRankingUseCase.haversine(
                                        c.getLatitude(), c.getLongitude(), deliveryLat, deliveryLon);
                                return (d1 + d2) <= dMax;
                            })
                            .toList();

                    if (spatialCandidates.isEmpty()) {
                        if (delta < MAX_DELTA_KM) {
                            return runMatchingForNeed(
                                    deliveryNeedId, pickupLat, pickupLon, deliveryLat, deliveryLon,
                                    packetVolumeM3, pickupDeadline, requiredVehicleType, delta + DELTA_INCREMENT_KM);
                        }
                        return Mono.just(List.of());
                    }

                    return enrichWithTrunkVolume(spatialCandidates)
                            .flatMap(enriched -> {
                                List<FreelancerCandidate> eligible = enriched.stream()
                                        .filter(c -> {
                                            // D-191: an unknown trunk (null) is not filtered
                                            boolean fitsVolume = TrunkVolumes.fits(c.getAvailableTrunkVolumeM3(),
                                                    packetVolumeM3);
                                            boolean hasQuota = c.getRemainingDeliveries() != null
                                                    && c.getRemainingDeliveries() > 0;
                                            boolean rightVehicle = required == null || required ==
                                                    com.yowyob.tiibntick.core.gofreelancer.domain.model.enums
                                                            .vehicle.VehicleCategory.parse(c.getVehicleType());
                                            return fitsVolume && hasQuota && rightVehicle;
                                        })
                                        .toList();

                                if (eligible.isEmpty()) {
                                    if (delta < MAX_DELTA_KM) {
                                        return runMatchingForNeed(
                                                deliveryNeedId, pickupLat, pickupLon, deliveryLat, deliveryLon,
                                                packetVolumeM3, pickupDeadline, requiredVehicleType, delta + DELTA_INCREMENT_KM);
                                    }
                                    return Mono.just(List.of());
                                }

                                return topsisRankingUseCase.rankCandidates(eligible, pickupLat, pickupLon,
                                        required == null ? null : required.canonical().name());
                            });
                });
    }

    private Mono<List<FreelancerCandidate>> enrichWithTrunkVolume(List<FreelancerCandidate> candidates) {
        return reactor.core.publisher.Flux.fromIterable(candidates)
                .flatMap(candidate -> {
                    UUID fId = candidate.getFreelancerId();

                    Mono<FreelancerVehicle> vehicleMono = freelancerVehicleRepository
                            .findByFreelancerId(fId)
                            .defaultIfEmpty(new FreelancerVehicle());

                    Mono<Double> occupiedM3 = deliveryRepository
                            .sumOccupiedVolumeM3ByFreelancerId(fId)
                            .defaultIfEmpty(0.0);

                    Mono<com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer> freelancerMono =
                            gofpFreelancerRepository.findById(fId)
                                    .switchIfEmpty(Mono.defer(
                                            () -> gofpFreelancerRepository.findByCoreFreelancerId(fId)));

                    // a lookup error fails the matching (retried, then dead-lettered) instead of dropping the candidate
                    return Mono.zip(vehicleMono, occupiedM3, freelancerMono)
                            .map(t -> {
                                FreelancerVehicle vehicle = t.getT1();
                                double occupied = t.getT2();
                                var gofp = t.getT3();

                                // D-191: unknown trunk → null (not 0), so the volume filter leaves the courier in
                                candidate.setAvailableTrunkVolumeM3(
                                        TrunkVolumes.availableM3(vehicle, occupied, vehicleApplicationService));
                                if (vehicle.getVehicleType() != null) candidate.setVehicleType(vehicle.getVehicleType());

                                if (gofp != null && gofp.getRating() != null) {
                                    candidate.setRating(gofp.getRating());
                                }
                                if (gofp != null) {
                                    candidate.setRemainingDeliveries(gofp.getRemainingDeliveries());
                                }
                                return candidate;
                            })
                            .switchIfEmpty(Mono.defer(() ->
                                    Mono.zip(vehicleMono, occupiedM3).map(t -> {
                                        FreelancerVehicle vehicle = t.getT1();
                                        double occupied = t.getT2();
                                        candidate.setAvailableTrunkVolumeM3(
                                                TrunkVolumes.availableM3(vehicle, occupied, vehicleApplicationService));
                                        if (vehicle.getVehicleType() != null) {
                                            candidate.setVehicleType(vehicle.getVehicleType());
                                        }
                                        return candidate;
                                    })))
                            .onErrorResume(e -> {
                                log.warn("[Matching] Could not enrich candidate {}: {}", fId, e.getMessage());
                                candidate.setAvailableTrunkVolumeM3(0.0);
                                return Mono.just(candidate);
                            });
                })
                .flatMap(this::withLoyalty)
                .collectList();
    }

    /**
     * Lot C-54 — loyalty score (seniority + parcels delivered, bounded in [0, 1]) for TOPSIS C5. Absent
     * card service or failed lookup → 0, which leaves the other criteria to decide.
     */
    private Mono<FreelancerCandidate> withLoyalty(FreelancerCandidate candidate) {
        if (courierCards == null) return Mono.just(candidate);
        return courierCards.cardOfWireId(candidate.getFreelancerId())
                .map(card -> {
                    candidate.setLoyaltyScore(card.loyaltyScore());
                    if (candidate.getVehicleType() == null) candidate.setVehicleType(card.vehicleType());
                    return candidate;
                })
                .defaultIfEmpty(candidate)
                .onErrorReturn(candidate);
    }

    private UUID extractAnnouncementId(String payload) {
        if (payload == null || payload.isBlank()) {
            return null;
        }
        String trimmed = payload.trim();
        if (!trimmed.startsWith("{")) {
            try {
                return UUID.fromString(trimmed.replace("\"", ""));
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
        try {
            JsonNode root = objectMapper.readTree(trimmed);
            if (root.hasNonNull("aggregateId")) {
                return UUID.fromString(root.get("aggregateId").asText());
            }
            if (root.has("payload") && root.get("payload").hasNonNull("aggregateId")) {
                return UUID.fromString(root.get("payload").get("aggregateId").asText());
            }
            if (root.hasNonNull("announcementId")) {
                return UUID.fromString(root.get("announcementId").asText());
            }
            if (root.has("announcement") && root.get("announcement").hasNonNull("id")) {
                return UUID.fromString(root.get("announcement").get("id").asText());
            }
        } catch (Exception e) {
            log.debug("[Matching] Failed to parse announcement payload: {}", e.getMessage());
        }
        return null;
    }
}
