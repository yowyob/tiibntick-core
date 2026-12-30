package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.auth.application.port.out.IParcelRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.model.ParcelRules;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.RecipientChangeJournalPort;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RecipientChange;
import com.yowyob.tiibntick.core.gofreelancer.domain.policy.RecipientContacts;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * The sender changes who receives the parcel (D-315 Q7). Before the pickup it is free; between the pickup and the
 * hand-over it costs the fixed fee of the parcel rules, which the sender must accept first and which is recorded as a
 * supplement still due (the Kernel escrow is not touched: an administrator decides on that money). In every case the
 * old delivery code stops working, a new one goes to the new recipient according to their mode, the former recipient
 * is told (never in a surprise), and one immutable line is journaled.
 *
 * <p>Changing the delivery <em>address</em> after the pickup needs the courier's agreement and a new leg in the
 * delivery core: it is not part of this change (D-340).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecipientChangeService {

    public static final String PARCEL_CLOSED = "PARCEL_CLOSED";
    public static final String SUPPLEMENT_NOT_ACCEPTED = "SUPPLEMENT_NOT_ACCEPTED";
    public static final String NOTHING_CHANGED = "RECIPIENT_NOTHING_CHANGED";

    private final IDeliveryNeedRepository needs;
    private final DeliveryRepository deliveries;
    private final RecipientDesignationService designations;
    private final DeliveryOtpService otp;
    private final RecipientNotificationService notifications;
    private final RecipientChangeJournalPort journal;
    private final ObjectProvider<IParcelRulesPolicy> rules;

    /** What a change would cost right now. */
    public record Quote(String phase, BigDecimal feeAmount, String feeCurrency, boolean supplementRequired) { }

    /** What a change did. */
    public record Result(UUID changeId, String phase, BigDecimal feeAmount, String feeCurrency, String feeStatus,
                         String recipientMode) { }

    /** D-349: 30 quotes a minute per user. */
    private final PerUserRateLimiter quoteLimit = new PerUserRateLimiter(30);

    public Mono<Quote> quote(UUID tenantId, UUID needId, UUID callerId) {
        return quoteLimit.check(callerId).then(Mono.defer(() -> quoteNow(tenantId, needId, callerId)));
    }

    private Mono<Quote> quoteNow(UUID tenantId, UUID needId, UUID callerId) {
        return owned(needId, callerId).flatMap(need -> context(need).flatMap(ctx -> feeFor(tenantId, ctx.phase())
                .map(fee -> new Quote(ctx.phase(), fee.amount(), fee.currency(), fee.amount().signum() > 0))));
    }

    public Mono<Result> change(UUID tenantId, UUID needId, UUID callerId, RecipientDesignationService.Typed typed,
                               String language, boolean acceptSupplement) {
        return owned(needId, callerId).flatMap(need -> context(need).flatMap(ctx ->
                feeFor(tenantId, ctx.phase()).flatMap(fee -> {
                    if (fee.amount().signum() > 0 && !acceptSupplement) {
                        return Mono.error(new CodedStatusException(HttpStatus.CONFLICT, SUPPLEMENT_NOT_ACCEPTED,
                                "Le colis est déjà en route : ce changement coûte " + fee.amount().stripTrailingZeros()
                                        .toPlainString() + " " + fee.currency() + " de plus. Confirmez-le."));
                    }
                    return designations.designate(callerId, typed).flatMap(d ->
                            notifications.audienceOf(need).flatMap(former -> apply(tenantId, need, ctx, fee, d, language,
                                    former, callerId)));
                })));
    }

    public Flux<RecipientChange> history(UUID needId, UUID callerId) {
        return owned(needId, callerId).flatMapMany(n -> journal.findByNeed(n.getId()));
    }

    // ── internals ──────────────────────────────────────────────────────────────────────────────

    private record Context(Delivery delivery, String phase) { }

    private record Fee(BigDecimal amount, String currency) { }

    private Mono<DeliveryNeed> owned(UUID needId, UUID callerId) {
        return needs.findById(needId)
                .switchIfEmpty(Mono.error(new IllegalArgumentException("DeliveryNeed not found: " + needId)))
                .flatMap(need -> callerId != null && callerId.equals(need.getUserId())
                        ? Mono.just(need)
                        : Mono.error(new AccessDeniedException("This delivery need belongs to another user")));
    }

    private Mono<Context> context(DeliveryNeed need) {
        return deliveries.findByDeliveryNeedId(need.getId())
                .map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty())
                .flatMap(opt -> {
                    if (opt.isEmpty()) {
                        return Mono.just(new Context(null, RecipientChange.BEFORE_PICKUP));
                    }
                    Delivery delivery = opt.get();
                    if (!HandoverCodeService.deliveryStillOpen(delivery)) {
                        return Mono.error(new CodedStatusException(HttpStatus.CONFLICT, PARCEL_CLOSED,
                                "Le colis est déjà livré, annulé ou en échec : le destinataire ne peut plus changer"));
                    }
                    return Mono.just(new Context(delivery, HandoverCodeService.pickupStillOpen(delivery)
                            ? RecipientChange.BEFORE_PICKUP : RecipientChange.AFTER_PICKUP));
                });
    }

    private Mono<Fee> feeFor(UUID tenantId, String phase) {
        if (RecipientChange.BEFORE_PICKUP.equals(phase)) {
            return Mono.just(new Fee(BigDecimal.ZERO, ParcelRules.DEFAULT_CURRENCY));
        }
        IParcelRulesPolicy policy = rules.getIfAvailable();
        Mono<ParcelRules> rulesMono = policy == null ? Mono.just(ParcelRules.defaults())
                : policy.rulesOf(tenantId).onErrorReturn(ParcelRules.defaults());
        return rulesMono.map(r -> new Fee(r.recipientChangeFee(), r.currency()));
    }

    private Mono<Result> apply(UUID tenantId, DeliveryNeed need, Context ctx, Fee fee,
                               RecipientDesignationService.Designation d, String language,
                               RecipientNotificationService.Audience former, UUID callerId) {
        String before = snapshot(need);
        need.setRecipientMode(d.mode());
        need.setRecipientUserId(d.accountUserId());
        need.setRecipientFirstName(d.firstName());
        need.setRecipientLastName(d.lastName());
        need.setRecipientEmail(d.email());
        need.setRecipientPhone(d.phone());
        need.setRevealAt(d.revealAt());
        need.setGiftMessage(d.giftMessage());
        if (language != null && !language.isBlank()) {
            need.setRecipientLanguage(DeliveryNeedApplicationService.languageOf(language));
        }
        need.setRecipientInformedAt(null);
        need.setArrivalNotifiedAt(null);
        String after = snapshot(need);
        if (before.equals(after)) {
            return Mono.error(new CodedStatusException(HttpStatus.CONFLICT, NOTHING_CHANGED,
                    "Le destinataire est déjà celui-ci : rien n'est changé"));
        }
        boolean due = fee.amount().signum() > 0;
        RecipientChange line = new RecipientChange(UUID.randomUUID(), need.getId(),
                ctx.delivery() == null ? null : ctx.delivery().getId(), callerId, Instant.now(), ctx.phase(), "CONTACT",
                before, after, fee.amount(), fee.currency(), due ? "DUE" : "NONE", "NOT_NEEDED", null);
        need.markNotNew();
        return needs.save(need)
                .then(journal.record(line))
                .then(newCodeAndTell(tenantId, need, ctx, former))
                .thenReturn(new Result(line.id(), ctx.phase(), fee.amount(), fee.currency(), line.feeStatus(),
                        need.mode().name()));
    }

    /** A delivery with codes already issued gets a new delivery code; the people concerned are told. */
    private Mono<Void> newCodeAndTell(UUID tenantId, DeliveryNeed need, Context ctx,
                                      RecipientNotificationService.Audience former) {
        Delivery delivery = ctx.delivery();
        if (delivery == null || delivery.getDeliveryOtpHash() == null) {
            return Mono.empty();
        }
        return otp.reissueDeliveryCode(delivery).flatMap(code -> notifications.onRecipientChanged(tenantId,
                delivery.getId(), former, need, delivery.getTrackingCode(), code));
    }

    /** Mode, account, name and masked contacts: enough to read the journal, never a full address. */
    static String snapshot(DeliveryNeed need) {
        return "mode=" + need.mode() + "; account=" + need.getRecipientUserId() + "; name="
                + ((need.getRecipientFirstName() == null ? "" : need.getRecipientFirstName()) + " "
                + (need.getRecipientLastName() == null ? "" : need.getRecipientLastName())).strip()
                + "; email=" + RecipientContacts.maskEmail(need.getRecipientEmail())
                + "; phone=" + RecipientContacts.maskPhone(need.getRecipientPhone())
                + "; revealAt=" + need.getRevealAt() + "; gift=" + (need.getGiftMessage() != null)
                + "; language=" + need.getRecipientLanguage();
    }
}
