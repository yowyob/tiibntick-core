package com.yowyob.tiibntick.core.tp.adapter.out.persistence.r2dbc;

import com.yowyob.tiibntick.core.tp.adapter.out.persistence.entity.LoyaltyAccountEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Spring Data R2DBC repository for LoyaltyAccountEntity.
 *
 * @author MANFOUO Braun
 */
public interface LoyaltyAccountR2dbcRepository
        extends ReactiveCrudRepository<LoyaltyAccountEntity, UUID> {

    @Query("SELECT * FROM tnt_loyalty_accounts WHERE tenant_id = :tenantId AND third_party_id = :thirdPartyId")
    Mono<LoyaltyAccountEntity> findByTenantIdAndThirdPartyId(UUID tenantId, UUID thirdPartyId);

    @Query("SELECT COUNT(*) > 0 FROM tnt_loyalty_accounts WHERE tenant_id = :tenantId AND third_party_id = :thirdPartyId")
    Mono<Boolean> existsByTenantIdAndThirdPartyId(UUID tenantId, UUID thirdPartyId);

    @org.springframework.data.r2dbc.repository.Modifying
    @Query("INSERT INTO tnt_loyalty_transactions (loyalty_account_id, points_delta, type, external_ref) "
            + "VALUES (:accountId, :pointsDelta, :type, :externalRef) ON CONFLICT DO NOTHING")
    Mono<Integer> insertTransactionOnce(UUID accountId, int pointsDelta, String type, String externalRef);

    /** Creates the account unless one exists for the (tenant, third party): no race between two first uses. */
    @org.springframework.data.r2dbc.repository.Modifying
    @Query("INSERT INTO tnt_loyalty_accounts (id, tenant_id, third_party_id) VALUES (:id, :tenantId, :thirdPartyId) "
            + "ON CONFLICT (tenant_id, third_party_id) DO NOTHING")
    Mono<Integer> insertAccountIfAbsent(UUID id, UUID tenantId, UUID thirdPartyId);

    /** Atomic debit: no row is touched when the balance is lower than the request (no double spend, IDF-002). */
    @org.springframework.data.r2dbc.repository.Modifying
    @Query("UPDATE tnt_loyalty_accounts SET available_points = available_points - :points, "
            + "redeemed_points = redeemed_points + :points, updated_at = NOW() "
            + "WHERE id = :accountId AND available_points >= :points")
    Mono<Integer> debitIfEnough(UUID accountId, int points);

    /** Atomic credit: concurrent credits add up instead of overwriting each other. */
    @org.springframework.data.r2dbc.repository.Modifying
    @Query("UPDATE tnt_loyalty_accounts SET available_points = available_points + :points, "
            + "lifetime_points = lifetime_points + :points, updated_at = NOW() WHERE id = :accountId")
    Mono<Integer> addPoints(UUID accountId, int points);

    @org.springframework.data.r2dbc.repository.Modifying
    @Query("UPDATE tnt_loyalty_accounts SET current_tier = :tier, updated_at = NOW() WHERE id = :accountId")
    Mono<Integer> setTier(UUID accountId, String tier);
}
