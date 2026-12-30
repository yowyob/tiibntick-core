package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IMoneyBookRepository;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.RelayFee;
import com.yowyob.tiibntick.core.billing.wallet.domain.policy.RelayCustodyFeePolicy;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * What a relay point earns for keeping a parcel (D-367): computed at the retrieval from the relay's own tariff
 * ({@link RelayCustodyFeePolicy}) and written once per deposit, with its breakdown, so that the statement of the relay
 * and the board of unpaid settlements rest on the same figures. The Kernel cannot add a share to an escrow already held,
 * so the fee is settled afterwards: UNPAID until it is paid, then raised by the reminders.
 */
@Service
public class RelayFeeService {

    /** The tariff of the relay point (price per day, grace days, penalty per day). */
    public record Tariff(BigDecimal pricePerDay, int graceDays, BigDecimal penaltyPerDay) {
    }

    private final IMoneyBookRepository book;

    public RelayFeeService(IMoneyBookRepository book) {
        this.book = book;
    }

    /**
     * Computes and records the fee of a deposit retrieved at {@code retrievedAt}; idempotent per deposit (the fee
     * already recorded is returned).
     *
     * @param baseFee the deposit fee agreed at the deposit (already part of the deposit), 0 when none
     */
    public Mono<RelayFee> record(UUID tenantId, UUID depositId, UUID deliveryId, UUID relayPointId, UUID ownerActorId,
                                 UUID payerActorId, Instant depositedAt, Instant retrievedAt, Instant storageExpiresAt,
                                 Tariff tariff, BigDecimal baseFee, String currency, String paymentMethod) {
        return book.findRelayFee(depositId).switchIfEmpty(Mono.defer(() -> {
            RelayCustodyFeePolicy.Outcome o = RelayCustodyFeePolicy.compute(depositedAt, retrievedAt, storageExpiresAt,
                    tariff == null ? null : tariff.pricePerDay(), tariff == null ? 0 : tariff.graceDays(),
                    tariff == null ? null : tariff.penaltyPerDay());
            BigDecimal base = baseFee == null || baseFee.signum() < 0 ? BigDecimal.ZERO : baseFee;
            return book.saveRelayFee(new RelayFee(depositId, tenantId, deliveryId, relayPointId, ownerActorId,
                    payerActorId, o.daysKept(), o.billableDays(), base, o.custodyFee(), o.lateDays(), o.penalty(),
                    base.add(o.total()), currency == null ? "XAF" : currency, paymentMethod, retrievedAt));
        }));
    }
}
