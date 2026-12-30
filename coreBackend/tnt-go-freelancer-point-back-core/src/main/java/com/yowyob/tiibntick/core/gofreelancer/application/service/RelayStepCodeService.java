package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryLifecyclePort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IRelayStepCodeStore;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.RelayDepositRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.InvalidHandoverCodeException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.HandoverStep;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayStepCode;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * The deposit and exit codes of a relay point (D-269). The <b>counter</b> holds them: it reads them here and says them to
 * the courier, who types them in the app. The code of the deposit exists for a parcel that is coming to this relay point;
 * the code of the exit for a parcel that sits here and is not at its destination (the recipient's collection at the
 * destination uses the recipient's delivery code, never these). Once the step is done the code is closed and never
 * readable again.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RelayStepCodeService {

    public static final String NOT_EXPECTED = "RELAY_STEP_NOT_AVAILABLE";

    /**
     * What the counter reads: each code is {@code null} when it does not apply (or is over). {@code issuedNow} is
     * {@code true} when this very call created a code (D-351): a pure reading ({@link #peek}) never does.
     */
    public record StepCodes(UUID deliveryId, String status, String depositCode, String exitCode, boolean issuedNow) {
        public StepCodes(UUID deliveryId, String status, String depositCode, String exitCode) {
            this(deliveryId, status, depositCode, exitCode, false);
        }
    }

    private final DeliveryRepository deliveries;
    private final IDeliveryNeedRepository needs;
    private final IDeliveryLifecyclePort lifecycle;
    private final RelayDepositRepository deposits;
    private final IRelayStepCodeStore store;
    private final OtpService otpService;
    private final HandoverCodeCipher cipher;
    private final HandoverCodeVerifier verifier;

    /** The delivery of a parcel, found like the retrieval does: by need, announcement, then parcel id. */
    public Mono<Delivery> deliveryOfPacket(UUID packetId) {
        return deliveries.findByDeliveryNeedId(packetId)
                .switchIfEmpty(Mono.defer(() -> deliveries.findByAnnouncementId(packetId)))
                .switchIfEmpty(Mono.defer(() -> deliveries.findByParcelId(packetId)))
                .switchIfEmpty(Mono.error(() -> new CodedStatusException(HttpStatus.NOT_FOUND, "DELIVERY_NOT_FOUND",
                        "Aucune livraison pour le colis " + packetId)));
    }

    /**
     * The codes the counter of {@code relayPoint} may read for the parcel {@code packetId}, <b>issued on first reading</b>
     * (this call writes: it creates the code of a step that applies and has none yet, drops the one issued for another
     * relay point). Used by the explicit {@code POST} route and by the code-sending use case ({@code POST}); the
     * {@code GET} route only reaches it through its deprecated compatibility mode (D-351).
     */
    public Mono<StepCodes> read(GofpRelayPoint relayPoint, UUID packetId) {
        return codes(relayPoint, packetId, true);
    }

    /**
     * The same codes, <b>without any write</b> (D-351): a step that applies but has no code yet reads {@code null}, an
     * unreadable copy reads {@code null}, and nothing is created, replaced or deleted.
     */
    public Mono<StepCodes> peek(GofpRelayPoint relayPoint, UUID packetId) {
        return codes(relayPoint, packetId, false);
    }

    private Mono<StepCodes> codes(GofpRelayPoint relayPoint, UUID packetId, boolean issue) {
        UUID hubId = relayPoint.getCoreRelayPointId();
        return deliveryOfPacket(packetId).flatMap(delivery -> lifecycle.findStateAnyTenant(delivery.getId())
                .switchIfEmpty(Mono.error(() -> new CodedStatusException(HttpStatus.NOT_FOUND, "DELIVERY_NOT_FOUND",
                        "Livraison introuvable : " + delivery.getId())))
                .flatMap(state -> {
                    String status = state.status();
                    java.util.concurrent.atomic.AtomicBoolean issued = new java.util.concurrent.atomic.AtomicBoolean();
                    Mono<String> deposit = comingHere(delivery, relayPoint, status)
                            .flatMap(coming -> coming ? stepCode(delivery.getId(), hubId, RelayStepCode.Kind.DEPOSIT, issue, issued)
                                    : Mono.<String>empty());
                    Mono<String> exit = heldHere(delivery, hubId, status, state.atDestinationRelay())
                            .flatMap(held -> held ? stepCode(delivery.getId(), hubId, RelayStepCode.Kind.EXIT, issue, issued)
                                    : Mono.<String>empty());
                    return Mono.zip(deposit.map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty()),
                                    exit.map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty()))
                            .map(t -> new StepCodes(delivery.getId(), status, t.getT1().orElse(null), t.getT2().orElse(null),
                                    issued.get()));
                }));
    }

    /** The parcel is on its way and the sender chose this relay point (by either of its ids) to receive it. */
    private Mono<Boolean> comingHere(Delivery delivery, GofpRelayPoint rp, String status) {
        boolean onTheWay = DeliveryStatus.PICKED_UP.name().equals(status) || DeliveryStatus.IN_TRANSIT.name().equals(status);
        if (!onTheWay || delivery.getDeliveryNeedId() == null) {
            return Mono.just(false);
        }
        return needs.findById(delivery.getDeliveryNeedId())
                .map(n -> n.getTargetRelayPointId() != null
                        && (n.getTargetRelayPointId().equals(rp.getId()) || n.getTargetRelayPointId().equals(rp.getCoreRelayPointId())))
                .defaultIfEmpty(false);
    }

    private Mono<Boolean> heldHere(Delivery delivery, UUID hubId, String status, boolean atDestination) {
        if (!DeliveryStatus.AT_RELAY_HUB.name().equals(status) || atDestination) {
            return Mono.just(false);
        }
        Set<UUID> ids = new HashSet<>();
        if (delivery.getDeliveryNeedId() != null) ids.add(delivery.getDeliveryNeedId());
        if (delivery.getAnnouncementId() != null) ids.add(delivery.getAnnouncementId());
        return deposits.findByRelayPointId(hubId)
                .filter(d -> d.getRetrievedAt() == null && ids.contains(d.getPacketId()))
                .hasElements();
    }

    private Mono<String> stepCode(UUID deliveryId, UUID hubId, RelayStepCode.Kind kind, boolean issue,
                                  java.util.concurrent.atomic.AtomicBoolean issued) {
        if (!issue) {
            return store.findOpen(deliveryId, kind)
                    .filter(open -> hubId.equals(open.relayPointId()))
                    .flatMap(open -> Mono.justOrEmpty(cipher.decrypt(open.codeEnc())));
        }
        return issueOrRead(deliveryId, hubId, kind, issued);
    }

    private Mono<String> issueOrRead(UUID deliveryId, UUID hubId, RelayStepCode.Kind kind,
                                     java.util.concurrent.atomic.AtomicBoolean issued) {
        return store.discardOpenForOtherRelay(deliveryId, kind, hubId)
                .then(Mono.defer(() -> store.findOpen(deliveryId, kind)))
                .flatMap(existing -> {
                    String plain = cipher.decrypt(existing.codeEnc());
                    if (plain != null) {
                        return Mono.just(plain);
                    }
                    // unreadable copy (key changed): the code is replaced, the counter reads the new one
                    return store.consume(deliveryId, kind).then(Mono.<String>empty());
                })
                .switchIfEmpty(Mono.defer(() -> {
                    String code = otpService.generateOtp();
                    issued.set(true);
                    return Mono.fromCallable(() -> otpService.hashOtp(code)).subscribeOn(reactor.core.scheduler.Schedulers.boundedElastic())
                            .flatMap(hash -> store.issue(deliveryId, hubId, kind, hash, cipher.encrypt(code)))
                            .map(row -> cipher.decrypt(row.codeEnc()));
                }));
    }

    /**
     * The courier's deposit code, checked against the code held by the counter of {@code hubId}. Missing: 400; wrong or
     * never issued: 400 {@code INVALID_HANDOVER_CODE} (counted); blocked: 429.
     */
    public Mono<Void> requireDepositCode(UUID tenantId, UUID deliveryId, UUID hubId, String code) {
        return require(tenantId, deliveryId, hubId, code, RelayStepCode.Kind.DEPOSIT, HandoverStep.RELAY_DEPOSIT,
                "Un code de dépôt est requis pour déposer le colis au point relais. Demandez-le au guichet.",
                "Code de dépôt incorrect. Vérifiez le code auprès du guichet du point relais.");
    }

    /** The next courier's exit code, checked against the code held by the counter. */
    public Mono<Void> requireExitCode(UUID tenantId, UUID deliveryId, String code) {
        return require(tenantId, deliveryId, null, code, RelayStepCode.Kind.EXIT, HandoverStep.RELAY_EXIT,
                "Un code de sortie est requis pour reprendre le colis au point relais. Demandez-le au guichet.",
                "Code de sortie incorrect. Vérifiez le code auprès du guichet du point relais.");
    }

    private Mono<Void> require(UUID tenantId, UUID deliveryId, UUID hubId, String code, RelayStepCode.Kind kind,
                               HandoverStep step, String missing, String wrong) {
        if (code == null || code.isBlank()) {
            return Mono.error(new IllegalArgumentException(missing));
        }
        return store.findOpen(deliveryId, kind)
                .filter(open -> hubId == null || hubId.equals(open.relayPointId()))
                .map(RelayStepCode::codeHash)
                .defaultIfEmpty("")
                .flatMap(hash -> verifier.verify(tenantId, deliveryId, step, code, hash.isEmpty() ? null : hash))
                .flatMap(ok -> ok ? Mono.<Void>empty() : Mono.error(new InvalidHandoverCodeException(wrong)));
    }

    /** The step is done: its code is closed and never readable again. Best-effort (logged). */
    public Mono<Void> consume(UUID deliveryId, RelayStepCode.Kind kind) {
        return store.consume(deliveryId, kind).onErrorResume(e -> {
            log.error("RELAY_STEP_CODE_NOT_CLOSED delivery={} kind={}", deliveryId, kind, e);
            return Mono.empty();
        });
    }
}
