package com.yowyob.tiibntick.core.tp.application.service;

import com.yowyob.tiibntick.core.tp.application.port.in.command.EarnLoyaltyPointsCommand;
import com.yowyob.tiibntick.core.tp.application.port.in.command.RedeemLoyaltyPointsCommand;
import com.yowyob.tiibntick.core.tp.application.port.out.LoyaltyAccountRepository;
import com.yowyob.tiibntick.core.tp.application.port.out.TntTpEventPublisher;
import com.yowyob.tiibntick.core.tp.domain.event.TntTpDomainEvents.LoyaltyPointsEarnedEvent;
import com.yowyob.tiibntick.core.tp.domain.event.TntTpDomainEvents.LoyaltyPointsRedeemedEvent;
import com.yowyob.tiibntick.core.tp.domain.model.LoyaltyAccount;
import com.yowyob.tiibntick.core.tp.domain.exception.InsufficientLoyaltyPointsException;
import com.yowyob.tiibntick.core.tp.domain.model.enums.LoyaltyTier;
import com.yowyob.tiibntick.core.tp.domain.model.enums.LoyaltyTransactionType;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application service for loyalty program management.
 * Creates accounts on first interaction (lazy initialization).
 *
 * @author MANFOUO Braun
 */
@Service
public class LoyaltyService {

    private final LoyaltyAccountRepository loyaltyAccountRepository;
    private final TntClientProfileService profileService;
    private final TntTpEventPublisher eventPublisher;

    public LoyaltyService(
            LoyaltyAccountRepository loyaltyAccountRepository,
            TntClientProfileService profileService,
            TntTpEventPublisher eventPublisher) {
        this.loyaltyAccountRepository = loyaltyAccountRepository;
        this.profileService = profileService;
        this.eventPublisher = eventPublisher;
    }

    /** Largest credit of one manual call: a delivery earns 10 or 20 points (audit 2026-12-25, IDF-002). */
    public static final int MAX_POINTS_PER_EARN = 100;

    /**
     * Credits loyalty points after a successful delivery (manual route).
     *
     * <p>Idempotent per delivery, like the Kafka path: the movement is written first with {@code external_ref =
     * missionId}; a second call for the same delivery credits nothing and returns the account unchanged. The
     * amount is bounded by {@link #MAX_POINTS_PER_EARN}.
     */
    @RequirePermission(resource = "billing", action = "write")
    @Transactional
    public Mono<LoyaltyAccount> earn(EarnLoyaltyPointsCommand command) {
        if (command.deliveryId() == null || command.deliveryId().isBlank()) {
            return Mono.error(new IllegalArgumentException("missionId is required to credit points"));
        }
        if (command.points() <= 0 || command.points() > MAX_POINTS_PER_EARN) {
            return Mono.error(new IllegalArgumentException(
                    "points must be between 1 and " + MAX_POINTS_PER_EARN + ", got " + command.points()));
        }
        return creditOnce(command)
                .switchIfEmpty(Mono.defer(() -> getOrCreateAccount(command.tenantId(), command.thirdPartyId())));
    }

    /**
     * Credits the points earned by a completed delivery on behalf of the platform itself.
     *
     * <p>Trusted system path, without {@code @RequirePermission}: it is called by the Kafka consumer of
     * {@code DeliveryDelivered} ({@code tnt.delivery.events}), where no user security context exists (the annotated
     * {@link #earn} would always be refused there). Never expose it behind a web route.
     *
     * <p>Idempotent per delivery (lot L3): the movement is written first in {@code tnt_loyalty_transactions} with
     * {@code external_ref = missionId}, unique per account and type. A redelivered message finds it and credits
     * nothing: the result is then empty.
     */
    @Transactional
    public Mono<LoyaltyAccount> creditCompletedDelivery(EarnLoyaltyPointsCommand command) {
        if (command.deliveryId() == null || command.deliveryId().isBlank()) {
            return Mono.error(new IllegalArgumentException("missionId is required to credit a completed delivery"));
        }
        return creditOnce(command);
    }

    /** The movement is recorded once per delivery; empty when it was already. */
    private Mono<LoyaltyAccount> creditOnce(EarnLoyaltyPointsCommand command) {
        return getOrCreateAccount(command.tenantId(), command.thirdPartyId())
                .flatMap(account -> loyaltyAccountRepository.recordTransactionOnce(account.getId(), command.points(),
                        LoyaltyTransactionType.EARNED_FROM_DELIVERY.name(), command.deliveryId()))
                .flatMap(recorded -> Boolean.TRUE.equals(recorded) ? credit(command) : Mono.empty());
    }

    /** Atomic increment (concurrent credits add up), then the tier follows the new lifetime total. */
    private Mono<LoyaltyAccount> credit(EarnLoyaltyPointsCommand command) {
        return getOrCreateAccount(command.tenantId(), command.thirdPartyId())
                .flatMap(account -> loyaltyAccountRepository.addPoints(account.getId(), command.points())
                        .then(loyaltyAccountRepository.findById(account.getId())))
                .flatMap(saved -> {
                    LoyaltyTier tier = LoyaltyTier.fromPoints(saved.getLifetimePoints());
                    return (tier == saved.getCurrentTier() ? Mono.just(saved)
                            : loyaltyAccountRepository.setTier(saved.getId(), tier.name())
                            .then(loyaltyAccountRepository.findById(saved.getId())))
                            .flatMap(fresh -> {
                                var event = new LoyaltyPointsEarnedEvent(
                                        fresh.getId(), fresh.getTenantId(), fresh.getThirdPartyId(),
                                        command.points(), fresh.getAvailablePoints(),
                                        command.deliveryId(), Instant.now());
                                return eventPublisher.publish(event)
                                        .then(profileService.updateLoyaltyTierOnProfile(
                                                command.tenantId(), command.thirdPartyId(),
                                                fresh.getLifetimePoints()))
                                        .thenReturn(fresh);
                            });
                });
    }

    /**
     * Redeems loyalty points for a discount on a delivery invoice.
     *
     * <p>No double spend (IDF-002): the movement is recorded first per invoice (a retried call for the same invoice
     * spends nothing more and returns the account), then the balance is debited by a conditional update that
     * touches no row when the balance is too low, so two concurrent calls cannot both spend the same points.
     */
    @RequirePermission(resource = "billing", action = "write")
    @Transactional
    public Mono<LoyaltyAccount> redeem(RedeemLoyaltyPointsCommand command) {
        if (command.points() <= 0) {
            return Mono.error(new IllegalArgumentException("Points to redeem must be positive, got: " + command.points()));
        }
        return loyaltyAccountRepository.findByThirdPartyId(command.tenantId(), command.thirdPartyId())
                .switchIfEmpty(Mono.error(new IllegalStateException(
                        "No loyalty account for thirdPartyId=" + command.thirdPartyId())))
                .flatMap(account -> loyaltyAccountRepository.recordTransactionOnce(account.getId(), -command.points(),
                                LoyaltyTransactionType.REDEEMED_FOR_DISCOUNT.name(), command.invoiceId())
                        .flatMap(recorded -> !Boolean.TRUE.equals(recorded)
                                ? Mono.just(account)   // already spent for this invoice
                                : loyaltyAccountRepository.debitIfEnough(account.getId(), command.points())
                                .flatMap(debited -> !Boolean.TRUE.equals(debited)
                                        ? Mono.<LoyaltyAccount>error(new InsufficientLoyaltyPointsException(
                                                account.getThirdPartyId(), command.points(), account.getAvailablePoints()))
                                        : loyaltyAccountRepository.findById(account.getId())
                                        .flatMap(saved -> {
                                            var event = new LoyaltyPointsRedeemedEvent(
                                                    saved.getId(), saved.getTenantId(), saved.getThirdPartyId(),
                                                    command.points(), saved.getAvailablePoints(),
                                                    command.invoiceId(), Instant.now());
                                            return eventPublisher.publish(event).thenReturn(saved);
                                        }))));
    }

    @RequirePermission(resource = "loyalty", action = "read")
    public Mono<LoyaltyAccount> getByThirdPartyId(UUID tenantId, UUID thirdPartyId) {
        // a read creates nothing: a third party without an account sees an empty, unsaved one
        return loyaltyAccountRepository.findByThirdPartyId(tenantId, thirdPartyId)
                .switchIfEmpty(Mono.fromSupplier(() -> LoyaltyAccount.create(tenantId, thirdPartyId)));
    }

    /** Upsert: two first uses at once create one account, not a unique-key error. */
    private Mono<LoyaltyAccount> getOrCreateAccount(UUID tenantId, UUID thirdPartyId) {
        return loyaltyAccountRepository.findByThirdPartyId(tenantId, thirdPartyId)
                .switchIfEmpty(Mono.defer(() -> loyaltyAccountRepository
                        .insertIfAbsent(LoyaltyAccount.create(tenantId, thirdPartyId))
                        .then(loyaltyAccountRepository.findByThirdPartyId(tenantId, thirdPartyId))));
    }
}
