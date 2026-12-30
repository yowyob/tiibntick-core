package com.yowyob.tiibntick.core.tp.application.port.out;

import com.yowyob.tiibntick.core.tp.domain.model.LoyaltyAccount;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Output port: persistence for LoyaltyAccount.
 *
 * @author MANFOUO Braun
 */
public interface LoyaltyAccountRepository {

    Mono<LoyaltyAccount> save(LoyaltyAccount account);

    Mono<LoyaltyAccount> findByThirdPartyId(UUID tenantId, UUID thirdPartyId);

    Mono<LoyaltyAccount> findById(UUID accountId);

    Mono<Boolean> existsByThirdPartyId(UUID tenantId, UUID thirdPartyId);

    /**
     * Records a points movement of an account once per {@code (account, type, externalRef)}: {@code true} when
     * the row was written, {@code false} when a movement with the same reference already exists (unique index
     * {@code uq_tnt_loyalty_tx_account_type_ref}, lot L3).
     */
    Mono<Boolean> recordTransactionOnce(UUID accountId, int pointsDelta, String type, String externalRef);

    /** Creates the account unless one already exists; {@code true} when this call created it (no first-use race). */
    Mono<Boolean> insertIfAbsent(LoyaltyAccount account);

    /** Atomically removes points; {@code false} (nothing changed) when the balance is lower (IDF-002). */
    Mono<Boolean> debitIfEnough(UUID accountId, int points);

    /** Atomically adds points to the balance and to the lifetime total. */
    Mono<Boolean> addPoints(UUID accountId, int points);

    Mono<Boolean> setTier(UUID accountId, String tier);
}
