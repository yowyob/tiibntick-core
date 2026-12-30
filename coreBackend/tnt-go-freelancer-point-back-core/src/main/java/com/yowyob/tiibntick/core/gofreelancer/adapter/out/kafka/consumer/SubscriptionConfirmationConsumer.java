package com.yowyob.tiibntick.core.gofreelancer.adapter.out.kafka.consumer;

import com.yowyob.tiibntick.common.kafka.TntTopics;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpNotificationTemplates;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.kafka.event.SubscriptionAttemptEvent;
import com.yowyob.tiibntick.core.gofreelancer.application.service.FreelancerQuotaService;
import com.yowyob.tiibntick.core.gofreelancer.application.service.FreelancerVehicleApplicationService;
import com.yowyob.tiibntick.core.gofreelancer.application.usecase.TopsisRankingUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.usecase.TopsisRankingUseCase.FreelancerCandidate;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.AnnouncementSubscription;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.FreelancerVehicle;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.AnnouncementStatus;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IAnnouncementRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.AnnouncementSubscriptionRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.PushNotificationPort;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.FreelancerVehicleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Inbound Kafka adapter: consumes "subscription-attempts" events.
 *
 * <p>Mirrors ATANGA's {@code SubscriptionConfirmationConsumer} — adapted to the
 * hexagonal architecture of tnt-go-freelancer-point-back-core.
 *
 * <p>Flow per event:
 * <ol>
 *   <li>Check the announcement is still PUBLISHED.</li>
 *   <li>Check the freelancer has a valid quota ({@link FreelancerQuotaService}).</li>
 *   <li>Guard against duplicate subscriptions.</li>
 *   <li>Persist the {@link AnnouncementSubscription} with status {@code REGISTERED}.</li>
 *   <li>Re-rank ALL current subscribers via TOPSIS and notify the client.</li>
 * </ol>
 *
 * @author François-Charles ATANGA
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SubscriptionConfirmationConsumer {

    private final IAnnouncementRepository announcementRepository;
    private final AnnouncementSubscriptionRepository subscriptionRepository;
    private final GofpFreelancerRepository freelancerRepository;
    private final FreelancerVehicleRepository vehicleRepository;
    private final DeliveryRepository deliveryRepository;
    private final FreelancerVehicleApplicationService vehicleApplicationService;
    private final FreelancerQuotaService quotaService;
    private final TopsisRankingUseCase topsisRankingUseCase;
    private final PushNotificationPort pushNotificationPort;
    private final ReactiveListenerSupport listenerSupport;
    private final com.yowyob.tiibntick.core.gofreelancer.application.service.CourierCardService courierCards;
    private final com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository deliveryNeedRepository;
    private final com.yowyob.tiibntick.core.gofreelancer.application.port.in.AddressUseCase addressUseCase;

    // ── Kafka consumer ────────────────────────────────────────────────────────

    @KafkaListener(topics = TntTopics.GOFP_SUBSCRIPTION_ATTEMPTS, groupId = "tnt-go-freelancer-core-subscription-group",
            containerFactory = "gofpJsonKafkaListenerContainerFactory")
    public void consumeSubscriptionAttempt(SubscriptionAttemptEvent event) {
        log.info("[SubConfirm] Subscription attempt — announcementId={} freelancerId={}",
                event.getAnnouncementId(), event.getFreelancerId());

        // Lot L7 (spec §3.10): awaited on the container thread; a failure reaches the container (retries, then
        // tnt.dlq) instead of being lost in a detached subscription.
        listenerSupport.await(process(event));
    }

    // ── Processing pipeline ───────────────────────────────────────────────────

    private Mono<Void> process(SubscriptionAttemptEvent event) {
        UUID announcementId = event.getAnnouncementId();
        UUID freelancerId   = event.getFreelancerId();

        return announcementRepository.findById(announcementId)
                .switchIfEmpty(Mono.fromRunnable(() ->
                        log.warn("[SubConfirm] Announcement {} not found — ignoring attempt", announcementId)))
                .flatMap(announcement -> {

                    // 1. Announcement must still be PUBLISHED
                    if (announcement.getStatus() != AnnouncementStatus.PUBLISHED) {
                        log.warn("[SubConfirm] Rejected — announcement {} is {} (not PUBLISHED)",
                                announcementId, announcement.getStatus());
                        return Mono.empty();
                    }

                    // 2. Freelancer must have remaining quota
                    return quotaService.hasRemainingQuota(freelancerId)
                            .flatMap(eligible -> {
                                if (!eligible) {
                                    log.warn("[SubConfirm] Rejected — freelancer {} has no valid quota", freelancerId);
                                    return Mono.empty();
                                }

                                // 3. Guard against duplicates
                                return subscriptionRepository
                                        .findByAnnouncementIdAndFreelancerId(announcementId, freelancerId)
                                        .flatMap(existing -> {
                                            log.info("[SubConfirm] Freelancer {} already subscribed to announcement {} — ignored",
                                                    freelancerId, announcementId);
                                            return Mono.<Void>empty();
                                        })
                                        .switchIfEmpty(Mono.defer(() -> {
                                            // 4. Persist the subscription
                                            AnnouncementSubscription sub = new AnnouncementSubscription();
                                            sub.setId(UUID.randomUUID());
                                            sub.setAnnouncementId(announcementId);
                                            sub.setFreelancerId(freelancerId);
                                            sub.setStatus("REGISTERED");
                                            sub.setCreatedAt(Instant.now());

                                            return subscriptionRepository.save(sub)
                                                    .doOnSuccess(saved -> log.info(
                                                            "[SubConfirm] Subscription REGISTERED — freelancer {} → announcement {}",
                                                            freelancerId, announcementId))
                                                    .onErrorResume(DuplicateKeyException.class,
                                                            e -> alreadyRegistered(announcementId, freelancerId))
                                                    // 5. Re-rank all subscribers and notify client
                                                    .flatMap(saved -> rerankAndNotifyClient(
                                                            announcementId,
                                                            announcement.getClientId(),
                                                            announcement.getRequiredVehicleType(),
                                                            announcement.getDeliveryNeedId()));
                                        }));
                            });
                });
    }

    // ── Re-ranking ────────────────────────────────────────────────────────────

    /**
     * Fetches all current subscribers for the announcement, builds a
     * {@link FreelancerCandidate} list (with real rating + vehicleType),
     * runs TOPSIS (with optional vehicle-type filter), then notifies the client.
     *
     * @param announcementId      the announcement UUID
     * @param clientId            client who owns the announcement (notification target)
     * @param requiredVehicleType vehicle type required by the client, or null
     */
    private Mono<Void> rerankAndNotifyClient(UUID announcementId, UUID clientId,
                                              String requiredVehicleType, UUID deliveryNeedId) {

        return subscriptionRepository.findAllByAnnouncementId(announcementId)
                .flatMap(sub -> buildCandidate(sub.getFreelancerId()))
                .collectList()
                .flatMap(candidates -> {
                    if (candidates.isEmpty()) {
                        log.info("[SubConfirm] No candidates to rank for announcement {}", announcementId);
                        return Mono.empty();
                    }

                    // Distance (criterion C1) is measured to the pickup point of the announcement's delivery need;
                    // without it, to the centre of the candidates — never to the first subscriber, who would then
                    // sit at distance 0 and be favoured (audit 2026-12-25, GOFP-005).
                    return pickupOf(deliveryNeedId)
                            .map(java.util.Optional::of)
                            .defaultIfEmpty(java.util.Optional.empty())
                            .flatMap(pickup -> {
                                double refLat = pickup.map(p -> p[0]).orElseGet(() -> candidates.stream()
                                        .mapToDouble(FreelancerCandidate::getLatitude).average().orElse(0.0));
                                double refLon = pickup.map(p -> p[1]).orElseGet(() -> candidates.stream()
                                        .mapToDouble(FreelancerCandidate::getLongitude).average().orElse(0.0));
                                return topsisRankingUseCase.rankCandidates(
                                        candidates, refLat, refLon, requiredVehicleType);
                            })
                            .flatMap(ranked -> {
                                if (ranked.isEmpty()) {
                                    log.info("[SubConfirm] No candidates survive vehicle-type filter {} for announcement {}",
                                            requiredVehicleType, announcementId);
                                    return Mono.empty();
                                }

                                log.info("[SubConfirm] TOPSIS ranked {} candidates for announcement {} (vehicleType filter: {})",
                                        ranked.size(), announcementId, requiredVehicleType);

                                // Build notification message (same style as ATANGA)
                                String rankedIds = ranked.stream()
                                        .map(c -> c.getFreelancerId().toString().substring(0, 8))
                                        .reduce((a, b) -> a + ", " + b)
                                        .orElse("none");

                                int candidateCount = ranked.size();

                                if (clientId == null) {
                                    log.warn("[SubConfirm] Announcement {} has no clientId — cannot notify", announcementId);
                                    return Mono.empty();
                                }

                                java.util.Map<String, Object> params = new java.util.HashMap<>();
                                params.put("count", candidateCount);
                                params.put("ranking", rankedIds);
                                if (requiredVehicleType != null) {
                                    params.put("vehicleType", String.valueOf(requiredVehicleType));
                                }
                                return pushNotificationPort.sendLocalized(
                                        clientId,
                                        requiredVehicleType != null
                                                ? GofpNotificationTemplates.ANNOUNCEMENT_NEW_CANDIDATES_FILTERED
                                                : GofpNotificationTemplates.ANNOUNCEMENT_NEW_CANDIDATES,
                                        params);
                            });
                });
    }

    /** Pickup coordinates {lat, lon} of the announcement's delivery need; empty when unknown. */
    private Mono<double[]> pickupOf(UUID deliveryNeedId) {
        if (deliveryNeedId == null) return Mono.empty();
        return deliveryNeedRepository.findById(deliveryNeedId)
                .flatMap(need -> need.getPickupAddressId() == null ? Mono.<double[]>empty()
                        : addressUseCase.getAddressById(need.getPickupAddressId())
                                .flatMap(dto -> dto.getAddress() == null ? Mono.<double[]>empty()
                                        : Mono.justOrEmpty(dto.getAddress().getCoordinates()
                                                .map(c -> new double[]{c.getLatitude(), c.getLongitude()}))))
                .onErrorResume(e -> {
                    log.warn("[SubConfirm] Pickup of delivery need {} unavailable: {}", deliveryNeedId, e.getMessage());
                    return Mono.empty();
                });
    }

    // ── Candidate builder ─────────────────────────────────────────────────────

    /**
     * Builds a fully enriched {@link FreelancerCandidate} from a freelancer UUID:
     * <ul>
     *   <li>GPS position + real rating + totalDeliveries from {@link GofpFreelancer}</li>
     *   <li>{@code availableTrunkVolumeM3} = trunkTotal(m³) − occupiedByActiveDeliveries(m³), or {@code null} when
     *       the trunk is unknown (D-191, {@code TrunkVolumes})
     *       using the same logic as {@code MatchingUseCase#enrichWithTrunkVolume}:
     *       <ul>
     *         <li>trunkTotal = vehicle.trunkLength × width × height converted via
     *             {@link FreelancerVehicleApplicationService#calculateVolumeInM3}</li>
     *         <li>occupied = SUM(packet.length × width × height) for deliveries
     *             in PICKED_UP / IN_TRANSIT (joined via delivery_needs)</li>
     *       </ul>
     *   </li>
     *   <li>{@code vehicleType} — left null until tnt-resource-core client is wired;
     *       TOPSIS handles null gracefully (score 0.0).</li>
     * </ul>
     */
    private Mono<FreelancerCandidate> buildCandidate(UUID freelancerId) {

        Mono<GofpFreelancer> freelancerMono =
                freelancerRepository.findById(freelancerId)
                        .switchIfEmpty(freelancerRepository.findByCoreFreelancerId(freelancerId));

        Mono<FreelancerVehicle> vehicleMono =
                vehicleRepository.findByFreelancerId(freelancerId)
                        .defaultIfEmpty(new FreelancerVehicle());

        Mono<Double> occupiedM3 =
                deliveryRepository.sumOccupiedVolumeM3ByFreelancerId(freelancerId)
                        .defaultIfEmpty(0.0);

        // vehicle type of the courier card, so that an announcement requiring a vehicle type can match anybody at all
        Mono<String> vehicleTypeMono = courierCards.cardOfWireId(freelancerId)
                .map(card -> card.vehicleType() == null ? "" : card.vehicleType())
                .defaultIfEmpty("")
                .onErrorReturn("");

        return Mono.zip(freelancerMono, vehicleMono, occupiedM3, vehicleTypeMono)
                .map(t -> {
                    GofpFreelancer f  = t.getT1();
                    FreelancerVehicle v = t.getT2();
                    double occupied   = t.getT3();
                    String vehicleType = t.getT4().isEmpty() ? null : t.getT4();

                    double lat = f.getLatitudeGps()  != null ? f.getLatitudeGps()  : 0.0;
                    double lon = f.getLongitudeGps() != null ? f.getLongitudeGps() : 0.0;

                    // Available trunk capacity in m³ — D-191: same rule as the matching, unknown trunk → null
                    Double available = com.yowyob.tiibntick.core.gofreelancer.application.usecase.TrunkVolumes
                            .availableM3(v, occupied, vehicleApplicationService);

                    log.debug("[SubConfirm] Candidate {} — occupied={} m³, available={} m³ (null = trunk unknown)",
                            freelancerId, occupied, available);

                    return FreelancerCandidate.builder()
                            .freelancerId(freelancerId)
                            .latitude(lat)
                            .longitude(lon)
                            .rating(f.getRating())
                            .totalDeliveries(f.getTotalDeliveries())
                            .vehicleType(vehicleType)
                            .availableTrunkVolumeM3(available)
                            .build();
                });
    }

    /**
     * A concurrent attempt registered the same (announcement, freelancer) pair first (unique key): the subscription
     * exists, which is the intended outcome, and that attempt re-ranks the candidates. Only this typed duplicate is
     * absorbed; every other error reaches the listener container.
     */
    private Mono<AnnouncementSubscription> alreadyRegistered(UUID announcementId, UUID freelancerId) {
        log.info("[SubConfirm] Duplicate subscription (race condition) freelancer {} -> announcement {} — ignored",
                freelancerId, announcementId);
        return Mono.empty();
    }
}
