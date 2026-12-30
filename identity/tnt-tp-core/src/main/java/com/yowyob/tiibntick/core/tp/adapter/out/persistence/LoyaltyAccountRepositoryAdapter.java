package com.yowyob.tiibntick.core.tp.adapter.out.persistence;

import com.yowyob.tiibntick.core.tp.adapter.out.persistence.mapper.TntTpPersistenceMapper;
import com.yowyob.tiibntick.core.tp.adapter.out.persistence.r2dbc.LoyaltyAccountR2dbcRepository;
import com.yowyob.tiibntick.core.tp.application.port.out.LoyaltyAccountRepository;
import com.yowyob.tiibntick.core.tp.domain.model.LoyaltyAccount;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Adapter: implements LoyaltyAccountRepository using Spring Data R2DBC.
 *
 * @author MANFOUO Braun
 */
@Component
public class LoyaltyAccountRepositoryAdapter implements LoyaltyAccountRepository {

    private final LoyaltyAccountR2dbcRepository r2dbcRepo;
    private final TntTpPersistenceMapper mapper;

    public LoyaltyAccountRepositoryAdapter(LoyaltyAccountR2dbcRepository r2dbcRepo, TntTpPersistenceMapper mapper) {
        this.r2dbcRepo = r2dbcRepo;
        this.mapper = mapper;
    }

    @Override
    public Mono<LoyaltyAccount> save(LoyaltyAccount account) {
        return r2dbcRepo.existsById(account.getId())
                .flatMap(exists -> {
                    var entity = mapper.toEntity(account);
                    entity.setNew(!exists);
                    return r2dbcRepo.save(entity);
                })
                .map(mapper::toDomain);
    }

    @Override
    public Mono<LoyaltyAccount> findByThirdPartyId(UUID tenantId, UUID thirdPartyId) {
        return r2dbcRepo.findByTenantIdAndThirdPartyId(tenantId, thirdPartyId).map(mapper::toDomain);
    }

    @Override
    public Mono<LoyaltyAccount> findById(UUID accountId) {
        return r2dbcRepo.findById(accountId).map(mapper::toDomain);
    }

    @Override
    public Mono<Boolean> existsByThirdPartyId(UUID tenantId, UUID thirdPartyId) {
        return r2dbcRepo.existsByTenantIdAndThirdPartyId(tenantId, thirdPartyId);
    }

    @Override
    public Mono<Boolean> recordTransactionOnce(UUID accountId, int pointsDelta, String type, String externalRef) {
        return r2dbcRepo.insertTransactionOnce(accountId, pointsDelta, type, externalRef).map(rows -> rows > 0);
    }

    @Override
    public Mono<Boolean> insertIfAbsent(LoyaltyAccount account) {
        return r2dbcRepo.insertAccountIfAbsent(account.getId(), account.getTenantId(), account.getThirdPartyId())
                .map(rows -> rows > 0);
    }

    @Override
    public Mono<Boolean> debitIfEnough(UUID accountId, int points) {
        return r2dbcRepo.debitIfEnough(accountId, points).map(rows -> rows > 0);
    }

    @Override
    public Mono<Boolean> addPoints(UUID accountId, int points) {
        return r2dbcRepo.addPoints(accountId, points).map(rows -> rows > 0);
    }

    @Override
    public Mono<Boolean> setTier(UUID accountId, String tier) {
        return r2dbcRepo.setTier(accountId, tier).map(rows -> rows > 0);
    }
}
