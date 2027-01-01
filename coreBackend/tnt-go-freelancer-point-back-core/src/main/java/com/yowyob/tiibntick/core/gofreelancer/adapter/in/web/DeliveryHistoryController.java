package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryProofRepository;
import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryStatusJournal;
import com.yowyob.tiibntick.core.delivery.domain.model.entity.DeliveryProofRecord;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.DeliveryUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.service.DeliveryStatusApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * D-418 — the chain of states of the delivery of an announcement: each state the delivery took, when, and what was true then
 * (courier, attempt, relay, reason, lateness, agreed price; the hand-over proof on the final state). Same access rule as the
 * tracking of the announcement (its client, the courier assigned, staff).
 */
@RestController
@RequestMapping("/api/v1/deliveries")
@RequiredArgsConstructor
public class DeliveryHistoryController {

    private final DeliveryStatusApplicationService access;
    private final DeliveryUseCase deliveries;
    private final DeliveryStatusJournal journal;
    private final DeliveryProofRepository proofs;

    public record Proof(String photoUrl, String signatureUrl, Double latitude, Double longitude, Instant capturedAt) {}

    public record Step(UUID id, String from, String status, Instant at, UUID courierId, Integer attempts, UUID relayHubId,
                       String reason, boolean late, Instant estimatedAt, BigDecimal amount, String currency, Proof proof) {}

    public record History(UUID deliveryId, String currentStatus, List<Step> steps) {}

    @GetMapping("/tracking/announcement/{announcementId}/history")
    public Mono<ResponseEntity<History>> history(@PathVariable UUID announcementId,
                                                 @CurrentUser(required = false) TntSecurityContext ctx) {
        return access.assertCallerCanReadDeliveryOfAnnouncement(announcementId, ctx)
                .then(Mono.defer(() -> deliveries.trackDelivery(announcementId)))
                .flatMap(t -> t.getDeliveryId() == null ? Mono.<History>empty() : build(t.getDeliveryId(),
                        t.getStatus() == null ? null : t.getStatus().name()))
                .map(ResponseEntity::ok).defaultIfEmpty(ResponseEntity.notFound().build());
    }

    private Mono<History> build(UUID deliveryId, String current) {
        Mono<java.util.Optional<DeliveryProofRecord>> proof = proofs.findByDeliveryId(deliveryId)
                .map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty());
        return journal.history(deliveryId).collectList().zipWith(proof).map(t -> {
            java.util.Optional<DeliveryProofRecord> p = t.getT2();
            List<Step> steps = t.getT1().stream().map(c -> new Step(c.id(), c.fromStatus(), c.toStatus(), c.occurredAt(),
                    c.deliveryPersonId(), c.attemptCount(), c.relayHubId(), c.reason(), c.late(), c.estimatedDeliveryTime(),
                    c.agreedAmount(), c.agreedCurrency(),
                    "DELIVERED".equals(c.toStatus()) && p.isPresent() ? proofOf(p.get()) : null)).toList();
            return new History(deliveryId, current, steps);
        });
    }

    private static Proof proofOf(DeliveryProofRecord r) {
        return new Proof(r.photoUrl(), r.signatureUrl(), r.gpsLat(), r.gpsLng(), r.capturedAt());
    }
}
