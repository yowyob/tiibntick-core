package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.common.tenant.PlatformTenant;
import com.yowyob.tiibntick.core.auth.application.port.out.IMoneyRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.model.MoneyRules;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.ISettlementUseCase;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.command.RecordSettlementCommand;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.ICourierAgencyPort;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IKernelSettlementPort;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IMoneyBookRepository;
import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IPaymentMirrorRepository;
import com.yowyob.tiibntick.core.billing.wallet.domain.enums.SettlementMethod;
import com.yowyob.tiibntick.core.billing.wallet.domain.enums.SettlementStatus;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.AgencyShare;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.EscrowShares;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.PaymentIntent;
import com.yowyob.tiibntick.core.billing.wallet.domain.policy.AgencySharePolicy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * The agency's part of a delivery done by one of its couriers (D-367): a MERCHANT share of the escrow (or of the cash
 * collection) paid to the agency's Kernel wallet, {@code agencySharePercent} % of the price (10 % by default, set by
 * the administrator). The share is fixed when the intent is created — the Kernel cannot change the shares of an
 * escrow afterwards. An independent courier, an agency without wallet or a Kernel that does not answer gives no share
 * (the courier then keeps it): a delivery is never refused because of it.
 */
@Slf4j
@Service
public class AgencyShareService {

    private final ObjectProvider<ICourierAgencyPort> agencies;
    private final ObjectProvider<IMoneyRulesPolicy> rules;
    private final IKernelSettlementPort kernel;
    private final IMoneyBookRepository book;
    private final IPaymentMirrorRepository mirrors;
    private final ISettlementUseCase settlements;

    public AgencyShareService(ObjectProvider<ICourierAgencyPort> agencies, ObjectProvider<IMoneyRulesPolicy> rules,
                              IKernelSettlementPort kernel, IMoneyBookRepository book,
                              IPaymentMirrorRepository mirrors, ISettlementUseCase settlements) {
        this.agencies = agencies;
        this.rules = rules;
        this.kernel = kernel;
        this.book = book;
        this.mirrors = mirrors;
        this.settlements = settlements;
    }

    /**
     * The share to add to the merchant parts of a delivery, saved PENDING; empty when the courier is independent or
     * nothing can be paid. Never fails.
     */
    public Mono<EscrowShares.Part> prepare(UUID tenantId, UUID deliveryId, UUID courierActorId, BigDecimal price,
                                           BigDecimal platformLevy, String currency) {
        ICourierAgencyPort port = agencies.getIfAvailable();
        if (port == null || courierActorId == null) {
            return Mono.empty();
        }
        UUID tenant = tenantId != null ? tenantId : PlatformTenant.id();
        return Mono.defer(() -> port.agencyOf(tenant, courierActorId))
                .flatMap(agencyId -> percent(tenant).flatMap(percent -> {
                    BigDecimal amount = AgencySharePolicy.share(price, platformLevy, percent);
                    if (amount.signum() <= 0) {
                        return Mono.<EscrowShares.Part>empty();
                    }
                    return kernel.walletOfOwner(agencyId)
                            .flatMap(w -> book.saveAgencyShare(new AgencyShare(deliveryId, tenant, agencyId, w.id(),
                                            amount, currency == null ? "XAF" : currency, AgencyShare.Status.PENDING))
                                    .thenReturn(new EscrowShares.Part(w.id(), amount)))
                            .switchIfEmpty(Mono.defer(() -> {
                                log.warn("AGENCY_SHARE_NOT_APPLIED delivery={} agency={} — the agency has no Kernel "
                                        + "wallet: the courier keeps the part", deliveryId, agencyId);
                                return Mono.empty();
                            }));
                }))
                .onErrorResume(e -> {
                    log.warn("AGENCY_SHARE_NOT_APPLIED delivery={} courier={}: {}", deliveryId, courierActorId,
                            e.toString());
                    return Mono.empty();
                });
    }

    private Mono<BigDecimal> percent(UUID tenant) {
        IMoneyRulesPolicy policy = rules.getIfAvailable();
        return policy == null ? Mono.just(MoneyRules.defaults().agencySharePercent())
                : policy.rulesOf(tenant).map(MoneyRules::agencySharePercent)
                .defaultIfEmpty(MoneyRules.defaults().agencySharePercent());
    }

    /**
     * The delivery was settled (escrow released, or the cash remitted): the share is PAID and recorded as a settlement
     * towards the agency, for its statement. Does nothing without a pending share, or when the intent does not carry it.
     * Never fails.
     */
    public Mono<Void> settle(UUID deliveryId, SettlementMethod method, String kernelReference) {
        return book.findAgencyShare(deliveryId)
                .filter(s -> s.status() == AgencyShare.Status.PENDING)
                .flatMap(s -> mirrors.findIntentByDelivery(deliveryId)
                        .filter(i -> carries(i, s))
                        .flatMap(i -> settlements.record(new RecordSettlementCommand(s.tenantId(),
                                AgencyShare.SETTLEMENT_TYPE, deliveryId, i.payerActorId(), s.agencyId(), s.amount(),
                                s.currency(), method, SettlementStatus.PAID, kernelReference, BigDecimal.ZERO)))
                        .then(book.setAgencyShareStatus(deliveryId, AgencyShare.Status.PAID)))
                .then()
                .onErrorResume(e -> {
                    log.error("AGENCY_SHARE_UNRECORDED delivery={} — paid by the Kernel, statement line not saved: {}",
                            deliveryId, e.toString());
                    return Mono.empty();
                });
    }

    /** The escrow was refunded: nothing is paid to the agency. Never fails. */
    public Mono<Void> refunded(UUID deliveryId) {
        return book.findAgencyShare(deliveryId)
                .filter(s -> s.status() == AgencyShare.Status.PENDING)
                .flatMap(s -> book.setAgencyShareStatus(deliveryId, AgencyShare.Status.REFUNDED))
                .then()
                .onErrorResume(e -> Mono.empty());
    }

    static boolean carries(PaymentIntent intent, AgencyShare share) {
        return intent.shares() != null && intent.shares().merchants().stream()
                .anyMatch(p -> p.walletId().equals(share.walletId()) && p.amount().compareTo(share.amount()) == 0);
    }
}
