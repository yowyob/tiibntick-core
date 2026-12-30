package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.chat.application.port.in.ChatUseCase;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.chat.ParcelParticipationPolicy;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IRelayStepCodeStore;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayStepCode;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * Sending a handover code from one account to another through the parcel chat (D-270, D-271). The code is never typed
 * in a message: it is read where its holder legitimately reads it, sealed, and posted as a {@code CODE} message that every
 * view shows masked. The reader reveals it on purpose, and only while its step is not done; the trace left in the
 * conversation says that the platform transmitted a code, never which.
 *
 * <p>Four directions, each with its own source of the code: the owner sends the pickup code to the courier and the
 * delivery code to the recipient (an account); the recipient passes the delivery code he received on to the courier or
 * to the final counter; the counter sends its deposit or exit code to the courier. The delivery code never goes to an
 * intermediate relay. Sending from afar is allowed, but the sender must have been warned (and said so).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ParcelCodeService {

    public enum CodeKind { PICKUP, DELIVERY, DEPOSIT, EXIT }

    /** Where the code goes: a person, or the counter of a relay point. */
    public record Target(UUID toUserId, UUID toRelayPointId) { }

    public record Sent(UUID messageId, UUID deliveryId, UUID with, CodeKind kind) { }

    /** What a participant reads when revealing: {@code code} is null once the step is done. */
    public record Revealed(UUID messageId, UUID deliveryId, CodeKind kind, String state, String code) { }

    public static final String CODE_NOT_YOURS = "CODE_NOT_YOURS";
    public static final String WRONG_CODE_RECIPIENT = "WRONG_CODE_RECIPIENT";
    public static final String DELIVERY_CODE_ONLY_FOR_RECIPIENT = "DELIVERY_CODE_ONLY_FOR_RECIPIENT";
    public static final String RECIPIENT_HAS_NO_ACCOUNT = "RECIPIENT_HAS_NO_ACCOUNT";
    public static final String STEP_ALREADY_DONE = "STEP_ALREADY_DONE";
    public static final String REMOTE_SEND_NOT_ACKNOWLEDGED = "REMOTE_SEND_NOT_ACKNOWLEDGED";
    public static final String CODE_NOT_FORWARDABLE = "CODE_NOT_FORWARDABLE";
    public static final String NOT_A_CODE = "NOT_A_PARCEL_CODE";
    public static final String OPEN = "OPEN";
    public static final String DONE = "DONE";

    /** Fallback sentence kept in the message text; the apps translate the structured code {@link #TRACE_CODE} instead. */
    private static final String TRACE = "Code %s transmis par la plateforme.";
    public static final String TRACE_CODE = "CODE_SENT";

    private final ParcelParties parties;
    private final ChatUseCase chat;
    private final HandoverCodeCipher cipher;
    private final DeliveryOtpService otp;
    private final RelayStepCodeService relayCodes;
    private final RelayPointAccessGuard guard;
    private final IRelayStepCodeStore stepCodes;
    private final GofpFreelancerRepository freelancers;
    private final com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository users;

    /**
     * {@code fromRelayPointId} is only read for deposit and exit codes: the counter the sender works at. The caller
     * must hold the hand-over permission on that point, like the guichet reading codes does.
     */
    public Mono<Sent> send(UUID parcelId, UUID caller, TntSecurityContext ctx, CodeKind kind, Target to,
                           UUID fromRelayPointId, boolean remoteAcknowledged) {
        return acknowledged(remoteAcknowledged).then(Mono.defer(() -> parties.ofAnyId(parcelId)))
                .flatMap(parcel -> switch (kind) {
                    case PICKUP -> fromOwner(parcel, caller, to, kind, true);
                    case DELIVERY -> fromOwner(parcel, caller, to, kind, false);
                    case DEPOSIT, EXIT -> fromCounter(parcel, caller, ctx, kind, to, fromRelayPointId);
                });
    }

    /**
     * At the election the platform itself puts the delivery code in the recipient's parcel chat, on behalf of the owner
     * (D-314): the owner never has to read it. Nothing happens when the recipient has no account, or when the sender
     * keeps the code (the modes SELF, SURPRISE_*, NO_CONTACT never reach here with an account).
     */
    public Mono<Sent> sendDeliveryToRecipient(UUID deliveryId) {
        return parties.ofDelivery(deliveryId).flatMap(parcel -> {
            if (parcel.recipientUserId() == null || parcel.ownerUserId() == null
                    || !HandoverCodeService.deliveryStillOpen(parcel.delivery())) {
                return Mono.<Sent>empty();
            }
            return fromOwner(parcel, parcel.ownerUserId(), new Target(parcel.recipientUserId(), null), CodeKind.DELIVERY, false);
        });
    }

    /** The recipient hands the delivery code he received on to the courier, or to the final counter. */
    public Mono<Sent> forward(UUID messageId, UUID caller, Target to, boolean remoteAcknowledged) {
        return acknowledged(remoteAcknowledged)
                .then(Mono.defer(() -> chat.sealedCode(messageId, caller)))
                .flatMap(sealed -> {
                    Unsealed code = unseal(sealed.token());
                    return parties.ofDelivery(code.deliveryId()).flatMap(parcel -> {
                        if (code.kind() != CodeKind.DELIVERY || !caller.equals(parcel.recipientUserId())) {
                            return Mono.<Sent>error(refusal(HttpStatus.FORBIDDEN, CODE_NOT_FORWARDABLE,
                                    "Seul le destinataire peut transmettre le code de livraison qu'il a reçu"));
                        }
                        UUID with;
                        if (to.toRelayPointId() != null) {
                            ParcelParties.Counter finalCounter = parcel.finalCounter();
                            if (finalCounter == null || !finalCounter.answersTo(to.toRelayPointId())) {
                                return Mono.<Sent>error(refusal(HttpStatus.FORBIDDEN, WRONG_CODE_RECIPIENT,
                                        "Le code de livraison ne va qu'au point relais de destination"));
                            }
                            with = finalCounter.point().getId();
                        } else if (to.toUserId() != null && to.toUserId().equals(parcel.courierUserId())) {
                            with = to.toUserId();
                        } else {
                            return Mono.<Sent>error(refusal(HttpStatus.FORBIDDEN, WRONG_CODE_RECIPIENT,
                                    "Le code de livraison ne va qu'au livreur du colis ou au point relais de destination"));
                        }
                        return stillOpen(parcel, CodeKind.DELIVERY, code.code()).flatMap(open -> open
                                ? post(parcel, caller, CodeKind.DELIVERY, code.code(), with)
                                : Mono.<Sent>error(done()));
                    });
                });
    }

    /** A participant of the conversation reveals the code; once its step is done the answer says so and holds no code. */
    public Mono<Revealed> reveal(UUID messageId, UUID caller) {
        return chat.sealedCode(messageId, caller).flatMap(sealed -> {
            Unsealed code = unseal(sealed.token());
            return parties.ofDelivery(code.deliveryId())
                    .flatMap(parcel -> stillOpen(parcel, code.kind(), code.code()))
                    .map(open -> new Revealed(messageId, code.deliveryId(), code.kind(), open ? OPEN : DONE,
                            open ? code.code() : null));
        });
    }

    /** One party the caller can talk to or send a code to. {@code key} is what the chat calls {@code with}. */
    public record PartyView(UUID key, String role, String name) { }

    public record PartiesView(UUID deliveryId, UUID needId, String status, java.util.List<String> myRoles,
                              java.util.List<PartyView> others) { }

    /** The delivery id the chat uses and the people the caller may talk to, for the screens. */
    public Mono<PartiesView> partiesFor(UUID parcelId, UUID caller) {
        return parties.ofAnyId(parcelId).flatMap(parcel -> {
            var all = ParcelParticipationPolicy.partiesOf(parcel);
            var mine = all.stream().filter(p -> p.users().contains(caller)).toList();
            if (mine.isEmpty()) {
                return Mono.<PartiesView>error(new org.springframework.security.access.AccessDeniedException(
                        "You do not take part in this parcel"));
            }
            return reactor.core.publisher.Flux.fromIterable(all)
                    .filter(p -> mine.stream().noneMatch(m -> m.key().equals(p.key())))
                    .concatMap(p -> nameOf(parcel, p).map(n -> new PartyView(p.key(), p.role(), n)))
                    .collectList()
                    .map(others -> new PartiesView(parcel.deliveryId(), parcel.need().getId(),
                            parcel.delivery().getStatus() == null ? null : parcel.delivery().getStatus().name(),
                            mine.stream().map(ParcelParticipationPolicy.Party::role).toList(), others));
        });
    }

    private Mono<String> nameOf(ParcelParties.Context parcel, ParcelParticipationPolicy.Party party) {
        if (ParcelParticipationPolicy.COUNTER.equals(party.role())) {
            return Mono.just(parcel.counters().stream().filter(c -> c.point().getId().equals(party.key()))
                    .map(c -> c.point().getName() == null ? "" : c.point().getName()).findFirst().orElse(""));
        }
        return users.findByCoreUserId(party.key())
                .map(u -> ((u.getFirstName() == null ? "" : u.getFirstName()) + " "
                        + (u.getLastName() == null ? "" : u.getLastName())).strip())
                .defaultIfEmpty("");
    }

    // ── the two sources of a code ──────────────────────────────────────

    private Mono<Sent> fromOwner(ParcelParties.Context parcel, UUID caller, Target to, CodeKind kind, boolean pickup) {
        if (!caller.equals(parcel.ownerUserId())) {
            return Mono.error(refusal(HttpStatus.FORBIDDEN, CODE_NOT_YOURS,
                    "Seul le propriétaire du colis envoie ce code"));
        }
        UUID target = to.toUserId();
        if (pickup) {
            if (target == null || !target.equals(parcel.courierUserId())) {
                return Mono.error(refusal(HttpStatus.FORBIDDEN, WRONG_CODE_RECIPIENT,
                        "Le code de retrait ne va qu'au livreur du colis"));
            }
        } else {
            if (parcel.recipientUserId() == null) {
                return Mono.error(refusal(HttpStatus.CONFLICT, RECIPIENT_HAS_NO_ACCOUNT,
                        "Le destinataire n'a pas de compte : donnez-lui le code vous-même"));
            }
            if (target != null && target.equals(parcel.courierUserId())) {
                return Mono.error(refusal(HttpStatus.FORBIDDEN, DELIVERY_CODE_ONLY_FOR_RECIPIENT,
                        "Le code de livraison n'est remis qu'au destinataire final"));
            }
            if (target == null || !target.equals(parcel.recipientUserId())) {
                return Mono.error(refusal(HttpStatus.FORBIDDEN, WRONG_CODE_RECIPIENT,
                        "Le code de livraison ne va qu'au destinataire du colis"));
            }
        }
        boolean open = pickup ? HandoverCodeService.pickupStillOpen(parcel.delivery())
                : HandoverCodeService.deliveryStillOpen(parcel.delivery());
        if (!open) {
            return Mono.error(done());
        }
        return otp.readHandoverCodes(parcel.delivery(), pickup, !pickup)
                .flatMap(codes -> post(parcel, caller, kind, pickup ? codes.pickupCode() : codes.deliveryCode(), target));
    }

    private Mono<Sent> fromCounter(ParcelParties.Context parcel, UUID caller, TntSecurityContext ctx, CodeKind kind,
                                   Target to, UUID fromRelayPointId) {
        if (fromRelayPointId == null) {
            return Mono.error(new IllegalArgumentException("fromRelayPointId is required: the counter that sends the code"));
        }
        UUID target = to.toUserId();
        if (target == null) {
            return Mono.error(refusal(HttpStatus.FORBIDDEN, WRONG_CODE_RECIPIENT,
                    "Le code de dépôt ou de sortie ne va qu'au livreur"));
        }
        return guard.requireOnPoint(fromRelayPointId, ctx, a -> a.hasPermission("delivery", "relay-handoff"))
                .flatMap(rp -> {
                    boolean theCourier = target.equals(parcel.courierUserId());
                    Mono<Boolean> allowed = theCourier ? Mono.just(true)
                            : kind == CodeKind.EXIT
                                    ? freelancers.findByCoreUserId(target).hasElement()
                                    : Mono.just(false);
                    return allowed.flatMap(ok -> {
                        if (!ok) {
                            return Mono.<Sent>error(refusal(HttpStatus.FORBIDDEN, WRONG_CODE_RECIPIENT,
                                    "Le code de dépôt ne va qu'au livreur du colis ; celui de sortie à un livreur"));
                        }
                        return relayCodes.read(rp, parcel.need().getId()).flatMap(codes -> {
                            String code = kind == CodeKind.DEPOSIT ? codes.depositCode() : codes.exitCode();
                            if (code == null) {
                                return Mono.<Sent>error(refusal(HttpStatus.CONFLICT, RelayStepCodeService.NOT_EXPECTED,
                                        "Ce code n'est pas disponible à ce point relais pour ce colis"));
                            }
                            return post(parcel, caller, kind, code, target);
                        });
                    });
                });
    }

    // ── posting and checking ───────────────────────────────────────────

    private Mono<Sent> post(ParcelParties.Context parcel, UUID caller, CodeKind kind, String code, UUID with) {
        UUID deliveryId = parcel.deliveryId();
        String token = cipher.encrypt(kind + "|" + deliveryId + "|" + code);
        return chat.postCode(ParcelParticipationPolicy.CONTEXT_TYPE, deliveryId, caller, with, token)
                .flatMap(view -> chat.postSystem(ParcelParticipationPolicy.CONTEXT_TYPE, deliveryId, threadOf(parcel, caller, with),
                                TRACE_CODE, java.util.Map.of("kind", kind.name()), TRACE.formatted(label(kind)))
                        .onErrorResume(e -> {
                            log.warn("PARCEL_CODE_TRACE_MISSING delivery={} kind={}: {}", deliveryId, kind, e.toString());
                            return Mono.empty();
                        })
                        .then(Mono.fromSupplier(() -> {
                            log.info("PARCEL_CODE_SENT delivery={} kind={} from={} to={}", deliveryId, kind, caller, with);
                            return new Sent(view.id(), deliveryId, with, kind);
                        })));
    }

    private static UUID threadOf(ParcelParties.Context parcel, UUID caller, UUID with) {
        ParcelParties.Counter counter = parcel.counter(with);
        UUID other = counter != null ? counter.point().getId() : with;
        UUID own = ParcelParticipationPolicy.partiesOf(parcel).stream()
                .filter(p -> p.users().contains(caller) && !p.key().equals(other))
                .map(ParcelParticipationPolicy.Party::key).findFirst().orElse(caller);
        return ParcelParticipationPolicy.threadId(parcel.deliveryId(), own, other);
    }

    private static String label(CodeKind kind) {
        return switch (kind) {
            case PICKUP -> "de retrait";
            case DELIVERY -> "de livraison";
            case DEPOSIT -> "de dépôt";
            case EXIT -> "de sortie";
        };
    }

    /** The step of this code is not done yet, and the code is still the one the step expects. */
    private Mono<Boolean> stillOpen(ParcelParties.Context parcel, CodeKind kind, String code) {
        Delivery delivery = parcel.delivery();
        return switch (kind) {
            case PICKUP -> Mono.just(HandoverCodeService.pickupStillOpen(delivery));
            case DELIVERY -> Mono.just(HandoverCodeService.deliveryStillOpen(delivery));
            case DEPOSIT -> openStepCode(delivery.getId(), RelayStepCode.Kind.DEPOSIT, code);
            case EXIT -> openStepCode(delivery.getId(), RelayStepCode.Kind.EXIT, code);
        };
    }

    private Mono<Boolean> openStepCode(UUID deliveryId, RelayStepCode.Kind kind, String code) {
        return stepCodes.findOpen(deliveryId, kind)
                .map(open -> code.equals(cipher.decrypt(open.codeEnc())))
                .defaultIfEmpty(false);
    }

    private Mono<Void> acknowledged(boolean remoteAcknowledged) {
        return remoteAcknowledged ? Mono.empty() : Mono.error(refusal(HttpStatus.CONFLICT, REMOTE_SEND_NOT_ACKNOWLEDGED,
                "Envoyer un code à distance l'expose : confirmez que la personne est bien celle attendue"));
    }

    private static CodedStatusException done() {
        return refusal(HttpStatus.CONFLICT, STEP_ALREADY_DONE, "Cette étape est déjà faite : le code n'est plus utile");
    }

    private static CodedStatusException refusal(HttpStatus status, String code, String reason) {
        return new CodedStatusException(status, code, reason);
    }

    private record Unsealed(CodeKind kind, UUID deliveryId, String code) { }

    private Unsealed unseal(String token) {
        String plain = cipher.decrypt(token);
        String[] parts = plain == null ? new String[0] : plain.split("\\|", 3);
        if (parts.length != 3) {
            throw refusal(HttpStatus.CONFLICT, NOT_A_CODE, "Ce message ne contient pas de code lisible");
        }
        try {
            return new Unsealed(CodeKind.valueOf(parts[0]), UUID.fromString(parts[1]), parts[2]);
        } catch (IllegalArgumentException e) {
            throw refusal(HttpStatus.CONFLICT, NOT_A_CODE, "Ce message ne contient pas de code lisible");
        }
    }
}
