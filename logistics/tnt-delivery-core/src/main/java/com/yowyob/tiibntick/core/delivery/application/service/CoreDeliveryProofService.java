package com.yowyob.tiibntick.core.delivery.application.service;

import com.yowyob.tiibntick.core.auth.application.port.out.IDeliveryOpsRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.model.DeliveryOpsRules;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.CompleteDeliveryCommand;
import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryPersonRepository;
import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryProofRepository;
import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryRecipientPort;
import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.delivery.domain.exception.DeliveryNotFoundException;
import com.yowyob.tiibntick.core.delivery.domain.exception.ProofRequiredException;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Delivery;
import com.yowyob.tiibntick.core.delivery.domain.model.entity.DeliveryProofRecord;
import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * The proof of delivery kept by the Core (D-371): written when a delivery is closed (whoever closes it), required to
 * close when the administrator asks for it, readable by the sender, the recipient, the courier and the dispute / support
 * staff, frozen while a dispute about the parcel is open.
 */
@Service
public class CoreDeliveryProofService {

    private static final Logger log = LoggerFactory.getLogger(CoreDeliveryProofService.class);

    /** Permissions of the staff who read a proof for a dispute or a support request. */
    static final Set<String> STAFF_PERMISSIONS = Set.of("dispute:resolve", "dispute:read", "dispute-admin:read",
            "delivery-admin:read", "delivery-admin:manage");

    private final DeliveryProofRepository proofs;
    private final DeliveryRepository deliveries;
    private final DeliveryPersonRepository deliveryPersons;
    private final ObjectProvider<IDeliveryOpsRulesPolicy> rules;
    private final ObjectProvider<DeliveryRecipientPort> recipients;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public CoreDeliveryProofService(DeliveryProofRepository proofs, DeliveryRepository deliveries,
                                    DeliveryPersonRepository deliveryPersons,
                                    ObjectProvider<IDeliveryOpsRulesPolicy> rules,
                                    ObjectProvider<DeliveryRecipientPort> recipients) {
        this(proofs, deliveries, deliveryPersons, rules, recipients, Clock.systemUTC());
    }

    CoreDeliveryProofService(DeliveryProofRepository proofs, DeliveryRepository deliveries,
                             DeliveryPersonRepository deliveryPersons, ObjectProvider<IDeliveryOpsRulesPolicy> rules,
                             ObjectProvider<DeliveryRecipientPort> recipients, Clock clock) {
        this.proofs = proofs;
        this.deliveries = deliveries;
        this.deliveryPersons = deliveryPersons;
        this.rules = rules;
        this.recipients = recipients;
        this.clock = clock;
    }

    /** What a reader sees. {@code frozenDisputeId} is shown to the staff only. */
    public record ProofView(UUID id, UUID deliveryId, UUID parcelId, String photoUrl, UUID photoFileId,
                            String photoHash, String signatureUrl, UUID signatureFileId, String signatureHash,
                            Double gpsLat, Double gpsLng, UUID authorId, String source, Instant capturedAt,
                            boolean frozen, Instant frozenAt, UUID frozenDisputeId) {
        static ProofView of(DeliveryProofRecord r, boolean staff) {
            return new ProofView(r.id(), r.deliveryId(), r.parcelId(), r.photoUrl(), r.photoFileId(), r.photoHash(),
                    r.signatureUrl(), r.signatureFileId(), r.signatureHash(), r.gpsLat(), r.gpsLng(), r.authorId(),
                    r.source(), r.capturedAt(), r.frozen(), r.frozenAt(), staff ? r.frozenDisputeId() : null);
        }
    }

    /** Source of a closure certified by the hand-over code at a relay counter: the code is its proof. */
    public static final String SOURCE_RELAY_CODE = "RELAY_CODE";

    /**
     * Fails with {@link ProofRequiredException} when the administrator asks for a proof and the command has none. A
     * retrieval at a relay counter ({@link #SOURCE_RELAY_CODE}) is certified by its code and is never refused here.
     */
    public Mono<Void> requireWhenAsked(CompleteDeliveryCommand cmd) {
        if (cmd.hasEvidence() || SOURCE_RELAY_CODE.equals(cmd.source())) {
            return Mono.empty();
        }
        return rulesOf(cmd.tenantId()).flatMap(r -> r.proofRequired()
                ? Mono.<Void>error(new ProofRequiredException(cmd.deliveryId())) : Mono.<Void>empty());
    }

    private Mono<DeliveryOpsRules> rulesOf(UUID tenantId) {
        IDeliveryOpsRulesPolicy policy = rules.getIfAvailable();
        if (policy == null) {
            return Mono.just(DeliveryOpsRules.defaults());
        }
        return policy.deliveryOpsRulesOf(tenantId).defaultIfEmpty(DeliveryOpsRules.defaults())
                .onErrorReturn(DeliveryOpsRules.defaults());
    }

    /**
     * Keeps the proof of the closure: photo or signature, fingerprints, position of the courier, author and instant.
     * Nothing is written when the command carries no photo, no signature and no position. The first closure wins.
     */
    public Mono<Void> record(Delivery delivery, CompleteDeliveryCommand cmd) {
        boolean position = cmd.gpsLat() != null && cmd.gpsLng() != null;
        if (!cmd.hasEvidence() && !position) {
            return Mono.empty();
        }
        DeliveryProofRecord row = new DeliveryProofRecord(UUID.randomUUID(), cmd.tenantId(), delivery.getId(),
                delivery.getParcel() != null ? delivery.getParcel().getId() : null,
                blankToNull(cmd.proofPhotoUrl()), cmd.photoFileId(), blankToNull(cmd.photoHash()),
                blankToNull(cmd.signatureUrl()), cmd.signatureFileId(), blankToNull(cmd.signatureHash()),
                position ? cmd.gpsLat() : null, position ? cmd.gpsLng() : null,
                cmd.deliveryPersonId(), cmd.source() == null || cmd.source().isBlank() ? "CORE" : cmd.source(),
                clock.instant(), false, null, null);
        return proofs.saveOnce(row).then();
    }

    /** Freezes the proofs of a parcel while a dispute about it is open. Best effort: logged, never blocks the dispute. */
    public Mono<Void> freezeForDispute(UUID parcelId, UUID disputeId) {
        if (parcelId == null || disputeId == null) {
            return Mono.empty();
        }
        return proofs.freezeByParcel(parcelId, disputeId, clock.instant())
                .doOnNext(n -> {
                    if (n > 0) {
                        log.info("{} proof(s) of parcel {} frozen by dispute {}", n, parcelId, disputeId);
                    }
                })
                .onErrorResume(e -> {
                    log.error("Proofs of parcel {} NOT frozen for dispute {} — to freeze by hand", parcelId, disputeId, e);
                    return Mono.empty();
                })
                .then();
    }

    /** Releases the proofs frozen for a dispute once its outcome is known. */
    public Mono<Void> releaseAfterDispute(UUID disputeId) {
        if (disputeId == null) {
            return Mono.empty();
        }
        return proofs.unfreezeByDispute(disputeId)
                .onErrorResume(e -> {
                    log.error("Proofs frozen for dispute {} NOT released — they stay frozen until fixed by hand",
                            disputeId, e);
                    return Mono.empty();
                })
                .then();
    }

    /**
     * Reads the proof of a delivery: the sender, the recipient, the courier or dispute / support staff only (403
     * otherwise); 404 when the delivery is unknown or holds no proof.
     */
    /** The immutable journal (D-376): the staff reading a proof leaves a line; absent, nothing is recorded. */
    private com.yowyob.tiibntick.common.audit.IAdminActionRecorder accessJournal;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setAccessJournal(com.yowyob.tiibntick.common.audit.IAdminActionRecorder accessJournal) {
        this.accessJournal = accessJournal;
    }

    public Mono<ProofView> read(UUID tenantId, UUID deliveryId, UUID userId, Set<String> permissions) {
        boolean staff = permissions != null && permissions.stream().anyMatch(STAFF_PERMISSIONS::contains);
        return deliveries.findById(tenantId, deliveryId)
                .switchIfEmpty(Mono.error(new DeliveryNotFoundException(deliveryId)))
                .flatMap(delivery -> mayRead(delivery, tenantId, userId, staff)
                        .flatMap(ok -> ok ? proofs.findByDeliveryId(deliveryId)
                                : Mono.<DeliveryProofRecord>error(new AccessDeniedException("Not a party of this delivery")))
                        .switchIfEmpty(Mono.error(new org.springframework.web.server.ResponseStatusException(
                                org.springframework.http.HttpStatus.NOT_FOUND, "No proof is kept for this delivery"))))
                .map(r -> ProofView.of(r, staff))
                // D-376: a member of the staff who reads the proof of a delivery leaves a line in the journal
                .flatMap(view -> staff && accessJournal != null && userId != null
                        ? accessJournal.record(new com.yowyob.tiibntick.common.audit.IAdminActionRecorder.AdminAction(
                                userId, "READ_DELIVERY_PROOF", "DELIVERY", deliveryId.toString(), tenantId, null, null))
                        .thenReturn(view)
                        : Mono.just(view));
    }

    private Mono<Boolean> mayRead(Delivery delivery, UUID tenantId, UUID userId, boolean staff) {
        if (staff) {
            return Mono.just(true);
        }
        if (userId == null) {
            return Mono.just(false);
        }
        if (userId.equals(delivery.getSenderId()) || userId.equals(delivery.getDeliveryPersonId())) {
            return Mono.just(true);
        }
        Mono<Boolean> courier = delivery.getDeliveryPersonId() == null ? Mono.just(false)
                : deliveryPersons.findByActorId(tenantId, userId)
                        .map(dp -> delivery.getDeliveryPersonId().equals(dp.getId())).defaultIfEmpty(false);
        return courier.flatMap(isCourier -> {
            if (isCourier) {
                return Mono.just(true);
            }
            DeliveryRecipientPort port = recipients.getIfAvailable();
            return port == null ? Mono.just(false)
                    : port.isRecipient(tenantId, delivery.getId(), userId).defaultIfEmpty(false)
                            .onErrorReturn(false);
        });
    }

    /** Whether a stored media file is held by a frozen proof (the media purge must keep it). */
    public Mono<Boolean> isFileHeld(UUID fileId) {
        return proofs.isFileHeld(fileId);
    }

    /** Deletes the proofs captured before the instant that no dispute holds. */
    public Mono<Long> purgeCapturedBefore(Instant before) {
        return proofs.deleteCapturedBefore(before);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
