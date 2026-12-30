package com.yowyob.tiibntick.core.billing.wallet.application.port.out;

import com.yowyob.tiibntick.core.billing.wallet.domain.model.AgencyShare;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.CashClosure;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.CodCollection;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.RelayFee;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.StatementLine;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.UnpaidSettlement;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * The Core's own money bookkeeping of the wave 4 (cash closures, cash on delivery, agency shares, relay fees, unpaid
 * settlements, statements) over {@code billing.*}. Mirrors of Kernel objects stay in {@link IPaymentMirrorRepository}.
 */
public interface IMoneyBookRepository {

    /** A collected cash amount not yet closed: a cash collection of a delivery paid in cash, or a cash on delivery. */
    record CashLine(String kind, UUID id, UUID tenantId, UUID deliveryId, UUID courierActorId, BigDecimal amountToRemit,
                    String currency, Instant collectedAt) {
        public static final String CASH = "CASH";
        public static final String COD = "COD";
    }

    // ── cash closures ───────────────────────────────────────────────────────

    /** COLLECTED lines of a courier with no closure yet, oldest first. */
    Flux<CashLine> openCashLines(UUID courierActorId);

    Mono<CashClosure> saveClosure(CashClosure closure);

    /** Marks every COLLECTED line of the courier with no closure as closed by {@code closureId}. */
    Mono<Long> attachLines(UUID closureId, UUID courierActorId);

    Flux<CashClosure> listClosures(String status, int limit, long offset);

    Mono<CashClosure> findClosure(UUID id);

    /** COLLECTED lines with no closure, not yet alerted, collected before {@code before}, oldest first. */
    Flux<CashLine> overdueLines(Instant before, int limit);

    Mono<Void> markAlerted(String kind, UUID id, Instant at);

    // ── cash on delivery ────────────────────────────────────────────────────

    Mono<CodCollection> findCod(UUID deliveryId);

    Mono<CodCollection> saveCod(CodCollection cod, boolean isNew);

    Flux<CodCollection> codOfCourier(UUID courierActorId);

    // ── agency share ────────────────────────────────────────────────────────

    Mono<AgencyShare> findAgencyShare(UUID deliveryId);

    /** Inserts or replaces the share of a delivery (an intent replaced before the payment). */
    Mono<AgencyShare> saveAgencyShare(AgencyShare share);

    Mono<AgencyShare> setAgencyShareStatus(UUID deliveryId, AgencyShare.Status status);

    // ── relay fees ──────────────────────────────────────────────────────────

    Mono<RelayFee> findRelayFee(UUID depositId);

    /** Idempotent per deposit: a fee already recorded is returned unchanged. */
    Mono<RelayFee> saveRelayFee(RelayFee fee);

    // ── unpaid settlements and statements ───────────────────────────────────

    /** UNPAID settlements, oldest first; {@code type} and {@code olderThan} are optional filters. */
    Flux<UnpaidSettlement> listUnpaid(String referenceType, Instant olderThan, int limit, long offset);

    /** UNPAID settlements older than {@code olderThan} that were not raised since {@code notRaisedSince}. */
    Flux<UnpaidSettlement> dueForReminder(Instant olderThan, Instant notRaisedSince, int limit);

    Mono<Void> bumpReminder(UUID settlementId, Instant at);

    /** A PAID escrow settlement of a delivery whose escrow mirror is not RELEASED: money recorded as paid, not released. */
    record InconsistentSettlement(UUID settlementId, UUID tenantId, UUID deliveryId, BigDecimal amount, String currency,
                                  String escrowStatus) {
    }

    Flux<InconsistentSettlement> paidSettlementsWithoutReleasedEscrow(int limit);

    /** Settlements paid to {@code partyId} created in {@code [from, to)}, oldest first. */
    Flux<StatementLine> statementLines(UUID partyId, Instant from, Instant to);
}
