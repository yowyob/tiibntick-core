package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.common.vo.Address;
import com.yowyob.tiibntick.core.auth.application.port.out.IParcelRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.model.DestinationChangeRules;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AddressDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.AddressUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DestinationChangeRequestStore;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryLifecyclePort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.PushNotificationPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.RecipientChangeJournalPort;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DestinationChangeRequest;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpNotificationTemplates;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RecipientChange;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The sender changes where the parcel goes — another address, or another relay point — once a courier is elected
 * (D-342). The courier accepts or refuses; the sender can cancel while they have not answered; without an answer the
 * request lapses and the destination stays. Before the pickup it is free; after it, the fee is the dynamic fee of
 * {@link DestinationChangePricing}, frozen in the request, which the sender must accept first. When the courier
 * accepts, the delivery need and the delivery of the core move to the new place, the recipient and the sender are told,
 * and one immutable line is journaled (the supplement, if any, is settled by an administrator's decision).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DestinationChangeService {

    public static final String NO_COURIER_YET = "NO_COURIER_YET";
    public static final String PLACE_REQUIRED = "PLACE_REQUIRED";
    public static final String PLACE_AMBIGUOUS = "PLACE_AMBIGUOUS";
    public static final String PLACE_WITHOUT_COORDINATES = "PLACE_WITHOUT_COORDINATES";
    public static final String REQUEST_PENDING = "DESTINATION_CHANGE_PENDING";
    public static final String REQUEST_NOT_FOUND = "DESTINATION_CHANGE_NOT_FOUND";
    public static final String REQUEST_CLOSED = "DESTINATION_CHANGE_CLOSED";
    /** Column sizes of {@code gofp_destination_change_requests}: a longer text would end in a 500. */
    static final int PLACE_LABEL_MAX = 300;
    static final int BREAKDOWN_MAX = 500;
    public static final String SUPPLEMENT_NOT_ACCEPTED = RecipientChangeService.SUPPLEMENT_NOT_ACCEPTED;

    private final DeliveryNeedApplicationService needService;
    private final IDeliveryNeedRepository needs;
    private final ParcelParties parties;
    private final DestinationChangeRequestStore requests;
    private final AddressUseCase addresses;
    private final GofpRelayPointRepository relayPoints;
    private final GofpFreelancerRepository freelancers;
    private final CourierCardService cards;
    private final DestinationChangePricing pricing;
    private final IDeliveryLifecyclePort core;
    private final RecipientChangeJournalPort journal;
    private final RecipientNotificationService recipientNotices;
    private final PushNotificationPort notifications;
    private final ObjectProvider<IParcelRulesPolicy> rules;

    /** Where the sender wants the parcel to go: a typed address, or a relay point; exactly one. */
    public record Place(AddressDTO address, UUID relayPointId) { }

    /** What the change would cost right now. */
    public record Quote(String kind, String phase, String place, BigDecimal extraKm, BigDecimal roadFactor,
                        BigDecimal feeAmount, String feeCurrency, String breakdown, int answerMinutes,
                        boolean supplementRequired) { }

    /** What the sender gets back from a request. */
    public record Requested(UUID requestId, String status, Instant expiresAt, Quote quote) { }

    // ── the sender ─────────────────────────────────────────────────────────────────────────────

    /** D-349: a quote creates an address, so one user gets 30 a minute. */
    private final PerUserRateLimiter quoteLimit = new PerUserRateLimiter(30);

    public Mono<Quote> quote(UUID tenantId, UUID needId, UUID callerId, Place place) {
        return quoteLimit.check(callerId).then(Mono.defer(() -> prepare(tenantId, needId, callerId, place).map(Prepared::quote)));
    }

    /** GOFP-026: a request also creates an address, so it has its own budget (a request/cancel loop was not limited). */
    private final PerUserRateLimiter requestLimit = new PerUserRateLimiter(30);

    public Mono<Requested> request(UUID tenantId, UUID needId, UUID callerId, Place place, boolean acceptSupplement) {
        return requestLimit.check(callerId).then(Mono.defer(() -> prepare(tenantId, needId, callerId, place))).flatMap(p -> {
            Quote q = p.quote();
            if (q.supplementRequired() && !acceptSupplement) {
                return Mono.error(new CodedStatusException(HttpStatus.CONFLICT, SUPPLEMENT_NOT_ACCEPTED,
                        "Le colis est déjà en route : ce changement coûte " + q.feeAmount().stripTrailingZeros().toPlainString()
                                + " " + q.feeCurrency() + " de plus (" + q.breakdown() + "). Confirmez-le."));
            }
            Instant now = Instant.now();
            DestinationChangeRequest r = new DestinationChangeRequest(UUID.randomUUID(), needId, p.ctx().deliveryId(),
                    callerId, p.ctx().courierUserId(), now, p.kind(), p.addressId(), p.relayPointId(), clip(q.place(), PLACE_LABEL_MAX), q.phase(),
                    q.extraKm(), q.roadFactor(), q.feeAmount(), q.feeCurrency(), clip(q.breakdown(), BREAKDOWN_MAX), DestinationChangeRequest.PENDING,
                    now.plus(q.answerMinutes(), ChronoUnit.MINUTES), null);
            return requests.insert(r)
                    .onErrorMap(DuplicateKeyException.class, e -> new CodedStatusException(HttpStatus.CONFLICT, REQUEST_PENDING,
                            "Une demande de changement est déjà en attente de réponse du livreur"))
                    .then(tellCourier(tenantId, r, p.ctx().delivery().getTrackingCode()))
                    .thenReturn(new Requested(r.id(), r.status(), r.expiresAt(), q));
        });
    }

    /** The sender takes the request back while the courier has not answered. */
    public Mono<DestinationChangeRequest> cancel(UUID tenantId, UUID requestId, UUID callerId) {
        return find(requestId).flatMap(r -> {
            if (!callerId.equals(r.requestedBy())) {
                return Mono.<DestinationChangeRequest>error(new AccessDeniedException("This request belongs to another user"));
            }
            return close(r, DestinationChangeRequest.CANCELLED).flatMap(done ->
                    notifications.notifyUser(scope(tenantId), r.courierUserId(), "IMPORTANT",
                                    GofpNotificationTemplates.DESTINATION_CHANGE_CANCELLED, Map.of("place", r.placeLabel()), null, null, null)
                            .onErrorResume(e -> swallow("courier told of the cancellation", e)).thenReturn(done));
        });
    }

    public Flux<DestinationChangeRequest> history(UUID needId, UUID callerId) {
        return needs.findById(needId).flatMapMany(need -> callerId != null && callerId.equals(need.getUserId())
                ? requests.findByNeed(needId)
                : Flux.error(new AccessDeniedException("This delivery need belongs to another user")));
    }

    // ── the courier ────────────────────────────────────────────────────────────────────────────

    public Flux<DestinationChangeRequest> pendingFor(UUID courierUserId) {
        return requests.findPendingForCourier(courierUserId).filter(r -> r.expiresAt().isAfter(Instant.now()));
    }

    public Mono<DestinationChangeRequest> respond(UUID tenantId, UUID requestId, UUID callerId, boolean accept) {
        return find(requestId).flatMap(r -> {
            if (!callerId.equals(r.courierUserId())) {
                return Mono.<DestinationChangeRequest>error(new AccessDeniedException("Only the elected courier answers"));
            }
            if (r.pending() && !r.expiresAt().isAfter(Instant.now())) {
                return expire(tenantId, r).then(Mono.<DestinationChangeRequest>error(new CodedStatusException(
                        HttpStatus.CONFLICT, REQUEST_CLOSED, "Le délai de réponse est écoulé : la destination reste la même")));
            }
            return accept ? accepted(tenantId, r) : refused(tenantId, r);
        });
    }

    /** Lets the requests whose time ran out lapse; the sender is told. @return how many lapsed */
    public Mono<Long> expireDue(Instant now) {
        return requests.findLapsed(now, 100).concatMap(r -> expire(scope(null), r)).filter(Boolean::booleanValue).count();
    }

    // ── internals ──────────────────────────────────────────────────────────────────────────────

    private record Prepared(ParcelParties.Context ctx, String kind, UUID addressId, UUID relayPointId, Quote quote) { }

    private Mono<DestinationChangeRequest> find(UUID id) {
        return requests.findById(id).switchIfEmpty(Mono.error(() -> new CodedStatusException(HttpStatus.NOT_FOUND,
                REQUEST_NOT_FOUND, "Aucune demande de changement " + id)));
    }

    private Mono<Prepared> prepare(UUID tenantId, UUID needId, UUID callerId, Place place) {
        boolean hasAddress = place != null && place.address() != null && place.address().getAddress() != null;
        boolean hasRelay = place != null && place.relayPointId() != null;
        if (!hasAddress && !hasRelay) {
            return Mono.error(new CodedStatusException(HttpStatus.BAD_REQUEST, PLACE_REQUIRED,
                    "Indiquez la nouvelle adresse ou le nouveau point relais"));
        }
        if (hasAddress && hasRelay) {
            return Mono.error(new CodedStatusException(HttpStatus.BAD_REQUEST, PLACE_AMBIGUOUS,
                    "Indiquez soit une adresse, soit un point relais, pas les deux"));
        }
        return parties.ofAnyId(needId).onErrorResume(CodedStatusException.class, e ->
                        ParcelParties.PARCEL_NOT_FOUND.equals(e.getCode())
                                ? Mono.error(new CodedStatusException(HttpStatus.CONFLICT, NO_COURIER_YET,
                                "Aucun livreur n'est encore élu pour ce colis : modifiez le besoin ou republiez l'annonce"))
                                : Mono.error(e))
                .flatMap(ctx -> {
                    if (callerId == null || !callerId.equals(ctx.ownerUserId())) {
                        return Mono.<Prepared>error(new AccessDeniedException("This delivery need belongs to another user"));
                    }
                    if (!HandoverCodeService.deliveryStillOpen(ctx.delivery())) {
                        return Mono.<Prepared>error(new CodedStatusException(HttpStatus.CONFLICT, RecipientChangeService.PARCEL_CLOSED,
                                "Le colis est déjà livré, annulé ou en échec : le lieu ne peut plus changer"));
                    }
                    if (ctx.courierUserId() == null) {
                        return Mono.<Prepared>error(new CodedStatusException(HttpStatus.CONFLICT, NO_COURIER_YET,
                                "Aucun livreur n'est encore élu pour ce colis : modifiez le besoin ou republiez l'annonce"));
                    }
                    return resolvePlace(ctx.need(), place).flatMap(t -> {
                        boolean after = !HandoverCodeService.pickupStillOpen(ctx.delivery());
                        return rulesFor(tenantId).flatMap(rules -> (after ? feeOf(tenantId, ctx, t.point()) : Mono.just(
                                        new DestinationChangePricing.Fee(null, null, BigDecimal.ZERO.setScale(2), "XAF",
                                                "Avant la collecte : gratuit")))
                                .map(fee -> new Prepared(ctx, t.kind(), t.addressId(), t.relayPointId(), new Quote(t.kind(),
                                        after ? RecipientChange.AFTER_PICKUP : RecipientChange.BEFORE_PICKUP, t.label(),
                                        fee.extraKm(), fee.roadFactor(), fee.amount(), fee.currency(), fee.breakdown(),
                                        rules.consentMinutes(), fee.amount().signum() > 0))));
                    });
                });
    }

    private Mono<DestinationChangeRules> rulesFor(UUID tenantId) {
        IParcelRulesPolicy policy = rules.getIfAvailable();
        return policy == null ? Mono.just(DestinationChangeRules.defaults())
                : policy.destinationChangeRulesOf(scope(tenantId)).onErrorReturn(DestinationChangeRules.defaults());
    }

    private record Target(String kind, UUID addressId, UUID relayPointId, String label, GeoPoint point, Address address) { }

    /** Where it goes: the address is stored once and its coordinates are required (the fee cannot be built without them). */
    private Mono<Target> resolvePlace(DeliveryNeed need, Place place) {
        if (place.address() != null) {
            Address a = place.address().getAddress();
            GeoPoint p = point(a);
            if (p == null) {
                return Mono.error(coordinates());
            }
            return addresses.createAddress(place.address()).map(dto -> new Target(DestinationChangeRequest.ADDRESS, dto.getId(),
                    null, label(a), p, a));
        }
        UUID target = place.relayPointId();
        return needService.requireProposableTarget(target)
                .then(Mono.defer(() -> relayPoints.findById(target)
                        .switchIfEmpty(Mono.defer(() -> relayPoints.findByCoreRelayPointId(target)))))
                .switchIfEmpty(Mono.error(() -> new CodedStatusException(HttpStatus.NOT_FOUND, "RELAY_POINT_UNKNOWN",
                        "Point relais inconnu : " + target)))
                .flatMap((GofpRelayPoint rp) -> addresses.getAddressById(rp.getPhysicalAccessAddressId())
                        .map(dto -> {
                            Address a = dto.getAddress();
                            GeoPoint p = a == null ? null : point(a);
                            if (p == null) {
                                throw coordinates();
                            }
                            return new Target(DestinationChangeRequest.RELAY_TARGET, dto.getId(), target,
                                    rp.getName() == null || rp.getName().isBlank() ? label(a) : rp.getName(), p, a);
                        }));
    }

    private Mono<DestinationChangePricing.Fee> feeOf(UUID tenantId, ParcelParties.Context ctx, GeoPoint newPlace) {
        UUID wire = ctx.delivery().getFreelancerId();
        Mono<GofpFreelancer> courier = freelancers.findByCoreFreelancerId(wire)
                .switchIfEmpty(Mono.defer(() -> freelancers.findById(wire)));
        Mono<GeoPoint> old = coordinatesOf(ctx.need().getDeliveryAddressId());
        return Mono.zip(courier.map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty()), old)
                .flatMap(t -> {
                    GofpFreelancer f = t.getT1().orElse(null);
                    Mono<GeoPoint> position = f != null && f.getLatitudeGps() != null && f.getLongitudeGps() != null
                            ? Mono.just(GeoPoint.of(f.getLatitudeGps(), f.getLongitudeGps()))
                            : coordinatesOf(ctx.need().getPickupAddressId());
                    Mono<CourierCardService.Card> card = f == null ? Mono.just(CourierCardService.Card.UNKNOWN) : cards.cardOf(f);
                    return Mono.zip(position, card).flatMap(pc -> {
                        List<UUID> ids = new ArrayList<>();
                        if (f != null) {
                            if (f.getCoreFreelancerId() != null) ids.add(f.getCoreFreelancerId());
                            if (f.getCoreUserId() != null) ids.add(f.getCoreUserId());
                            ids.add(f.getId());
                        } else {
                            ids.add(wire);
                        }
                        String vehicle = pc.getT2().vehicleType();
                        return pricing.price(scope(tenantId), ids, vehicle, modeOf(vehicle), pc.getT1(), t.getT2(), newPlace);
                    });
                });
    }

    private Mono<GeoPoint> coordinatesOf(UUID addressId) {
        if (addressId == null) {
            return Mono.error(coordinates());
        }
        return addresses.getAddressById(addressId).flatMap(dto -> {
            GeoPoint p = dto.getAddress() == null ? null : point(dto.getAddress());
            return p == null ? Mono.<GeoPoint>error(coordinates()) : Mono.just(p);
        });
    }

    private static CodedStatusException coordinates() {
        return new CodedStatusException(HttpStatus.UNPROCESSABLE_ENTITY, PLACE_WITHOUT_COORDINATES,
                "Le lieu n'a pas de coordonnées : choisissez-le sur la carte");
    }

    private static GeoPoint point(Address a) {
        return a.getCoordinates().map(c -> GeoPoint.of(c.getLatitude(), c.getLongitude())).orElse(null);
    }

    static String modeOf(String vehicleType) {
        String v = vehicleType == null ? "" : vehicleType.toLowerCase(Locale.ROOT);
        if (v.contains("bike") || v.contains("velo") || v.contains("vélo") || v.contains("bicycle")) {
            return "BICYCLE";
        }
        if (v.contains("car") || v.contains("taxi") || v.contains("van") || v.contains("camion") || v.contains("truck")
                || v.contains("bus")) {
            return "CAR";
        }
        return "MOTORCYCLE";
    }

    private static String label(Address a) {
        String street = a.getStreet().orElse(a.getLandmark().orElse(""));
        return (street.isBlank() ? "" : street + ", ") + a.getCity();
    }

    private Mono<Void> tellCourier(UUID tenantId, DestinationChangeRequest r, String trackingCode) {
        return notifications.notifyUser(scope(tenantId), r.courierUserId(), "IMPORTANT",
                        GofpNotificationTemplates.DESTINATION_CHANGE_REQUESTED, Map.of("ref", ref(trackingCode),
                                "place", r.placeLabel(), "fee", r.feeAmount().stripTrailingZeros().toPlainString(),
                                "currency", r.feeCurrency(), "until", r.expiresAt().toString()), null, null, null)
                .onErrorResume(e -> swallow("courier told of the request", e));
    }

    /** PENDING → CANCELLED / REFUSED / EXPIRED once. */
    private Mono<DestinationChangeRequest> close(DestinationChangeRequest r, String status) {
        return requests.move(r.id(), DestinationChangeRequest.PENDING, status, Instant.now()).flatMap(moved -> moved
                ? requests.findById(r.id())
                : Mono.<DestinationChangeRequest>error(new CodedStatusException(HttpStatus.CONFLICT, REQUEST_CLOSED,
                "Cette demande a déjà reçu une réponse")));
    }

    private Mono<DestinationChangeRequest> refused(UUID tenantId, DestinationChangeRequest r) {
        return close(r, DestinationChangeRequest.REFUSED).flatMap(done -> tellSender(tenantId, r,
                GofpNotificationTemplates.DESTINATION_CHANGE_REFUSED).thenReturn(done));
    }

    /** @return {@code true} when this call is the one that lapsed the request (a {@code Mono<Void>} would always be empty) */
    private Mono<Boolean> expire(UUID tenantId, DestinationChangeRequest r) {
        return requests.move(r.id(), DestinationChangeRequest.PENDING, DestinationChangeRequest.EXPIRED, Instant.now())
                .flatMap(moved -> moved ? tellSender(tenantId, r, GofpNotificationTemplates.DESTINATION_CHANGE_EXPIRED).thenReturn(true)
                        : Mono.just(false));
    }

    private Mono<Void> tellSender(UUID tenantId, DestinationChangeRequest r, String key) {
        return notifications.notifyUser(scope(tenantId), r.requestedBy(), "IMPORTANT", key, Map.of("place", r.placeLabel()),
                null, null, null).onErrorResume(e -> swallow("sender told of the answer", e));
    }

    /**
     * The courier agrees: the place moves everywhere it is kept, once. Only the courier who is still the elected one of
     * the delivery may agree: a request left by a courier who was replaced lapses.
     */
    private Mono<DestinationChangeRequest> accepted(UUID tenantId, DestinationChangeRequest r) {
        return parties.ofAnyId(r.deliveryNeedId()).flatMap(ctx -> {
            if (!r.courierUserId().equals(ctx.courierUserId())) {
                return expire(tenantId, r).then(Mono.<DestinationChangeRequest>error(new CodedStatusException(
                        HttpStatus.CONFLICT, REQUEST_CLOSED, "Vous n'êtes plus le livreur de ce colis : la destination reste la même")));
            }
            return close(r, DestinationChangeRequest.ACCEPTED).flatMap(done ->
                    apply(tenantId, r).onErrorResume(e -> requests.move(r.id(), DestinationChangeRequest.ACCEPTED,
                            DestinationChangeRequest.PENDING, Instant.now()).then(Mono.<Void>error(e)))
                            .thenReturn(done));
        });
    }

    private Mono<Void> apply(UUID tenantId, DestinationChangeRequest r) {
        return parties.ofAnyId(r.deliveryNeedId()).flatMap(ctx -> {
            if (!HandoverCodeService.deliveryStillOpen(ctx.delivery())) {
                return Mono.<Void>error(new CodedStatusException(HttpStatus.CONFLICT, RecipientChangeService.PARCEL_CLOSED,
                        "Le colis est déjà livré, annulé ou en échec"));
            }
            DeliveryNeed need = ctx.need();
            String before = snapshot(need);
            UUID newRelayPointId = DestinationChangeRequest.RELAY_TARGET.equals(r.kind()) ? r.newRelayPointId() : null;
            return addresses.getAddressById(r.newAddressId()).flatMap(dto -> {
                String after = "deliveryAddress=" + r.newAddressId() + "; relayPoint=" + newRelayPointId + "; place=" + r.placeLabel();
                boolean due = r.feeAmount().signum() > 0;
                RecipientChange line = new RecipientChange(UUID.randomUUID(), need.getId(), ctx.deliveryId(), r.requestedBy(),
                        Instant.now(), r.phase(), r.kind(), before, after, r.feeAmount(), r.feeCurrency(),
                        due ? "DUE" : "NONE", "ACCEPTED", r.breakdown() == null ? null
                        : r.breakdown().substring(0, Math.min(500, r.breakdown().length())));
                // audit 2026-12-25 (GOFP-010): the delivery of the core is the source of truth and moves first. The need is
                // only changed (in memory and in the base) once the core has the new place, so that a refusal of the core
                // leaves the need untouched and the request, put back to PENDING, can be accepted again with a correct
                // "before" snapshot in the journal.
                return core.redirect(scope(tenantId), ctx.deliveryId(), dto.getAddress())
                        .then(Mono.defer(() -> {
                            need.setDeliveryAddressId(r.newAddressId());
                            need.setTargetRelayPointId(newRelayPointId);
                            need.markNotNew();
                            return needs.save(need);
                        }))
                        .then(Mono.defer(() -> journal.record(line)))
                        .then(tellSender(tenantId, r, GofpNotificationTemplates.DESTINATION_CHANGE_ACCEPTED))
                        .then(recipientNotices.onPlaceChanged(scope(tenantId), need, ctx.delivery().getTrackingCode(), r.placeLabel())
                                .onErrorResume(e -> swallow("recipient told of the new place", e)));
            });
        });
    }

    private static String snapshot(DeliveryNeed need) {
        return "deliveryAddress=" + need.getDeliveryAddressId() + "; relayPoint=" + need.getTargetRelayPointId();
    }

    static String clip(String text, int max) {
        return text == null || text.length() <= max ? text : text.substring(0, max);
    }

    private static String ref(String trackingCode) {
        return trackingCode == null || trackingCode.isBlank() ? "" : " " + trackingCode;
    }

    private static UUID scope(UUID tenantId) {
        return tenantId != null ? tenantId : TenantContextHolder.marketTenant();
    }

    private static Mono<Void> swallow(String what, Throwable e) {
        log.warn("DESTINATION_CHANGE_STEP_FAILED step={}: {}", what, e.toString());
        return Mono.empty();
    }
}
