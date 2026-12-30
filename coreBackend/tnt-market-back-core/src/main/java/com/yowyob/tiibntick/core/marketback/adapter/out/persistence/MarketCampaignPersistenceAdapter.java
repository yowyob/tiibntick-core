package com.yowyob.tiibntick.core.marketback.adapter.out.persistence;

import com.yowyob.tiibntick.core.marketback.adapter.out.persistence.mapper.MarketCampaignMapper;
import com.yowyob.tiibntick.core.marketback.adapter.out.persistence.repository.R2dbcMarketCampaignRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketCampaignRepository;
import com.yowyob.tiibntick.core.marketback.domain.model.CampaignId;
import com.yowyob.tiibntick.core.marketback.domain.model.CampaignStatus;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketCampaign;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Outbound adapter — MarketCampaign persistence, backed by R2DBC on tnt_market.market_campaigns.
 *
 * @author MANFOUO Braun
 */
@Component
@RequiredArgsConstructor
public class MarketCampaignPersistenceAdapter implements IMarketCampaignRepository {

    private final R2dbcMarketCampaignRepository r2dbcRepository;
    private final MarketCampaignMapper mapper;
    @org.springframework.beans.factory.annotation.Qualifier("marketDatabaseClient")
    private final org.springframework.r2dbc.core.DatabaseClient db;

    @Override
    public Mono<MarketCampaign> save(MarketCampaign campaign) {
        // stored version carried over (LMA-001): a fresh entity at version 0 would never match a stored row
        return r2dbcRepository.findById(campaign.getId().value())
                .map(stored -> {
                    var e = mapper.toEntity(campaign, false);
                    e.setVersion(stored.getVersion());
                    // the counter is only moved by consumeUsage/releaseUsage: a stale copy never writes it back (D-360)
                    e.setUsageCount(stored.getUsageCount());
                    return e;
                })
                .switchIfEmpty(Mono.fromSupplier(() -> mapper.toEntity(campaign, true)))
                .flatMap(r2dbcRepository::save)
                .map(mapper::toDomain);
    }

    @Override
    public Mono<MarketCampaign> findById(CampaignId id) {
        return r2dbcRepository.findById(id.value()).map(mapper::toDomain);
    }

    @Override
    public Flux<MarketCampaign> findActiveCampaigns(String tenantId) {
        return r2dbcRepository.findByStatusAndTenantId(CampaignStatus.ACTIVE.name(), tenantId).map(mapper::toDomain);
    }

    @Override
    public Mono<MarketCampaign> findByPromoCode(String promoCode, String tenantId) {
        return r2dbcRepository.findFirstByPromoCodeIgnoreCaseAndTenantId(promoCode, tenantId).map(mapper::toDomain);
    }

    @Override
    public Flux<MarketCampaign> findByTenantId(String tenantId) {
        return r2dbcRepository.findByTenantId(tenantId).map(mapper::toDomain);
    }

    @Override
    public Flux<MarketCampaign> findByProviderId(java.util.UUID providerId, String tenantId) {
        return r2dbcRepository.findByProviderIdAndTenantId(providerId, tenantId).map(mapper::toDomain);
    }

    @Override
    public Mono<UsageOutcome> consumeUsage(CampaignId campaignId, java.util.UUID clientId, java.util.UUID orderId) {
        // one statement: the counter moves only below max_usage, and the usage row (primary key campaign + client)
        // is written from the bumped row; a second use by the same client violates the key and rolls the bump back
        return db.sql("""
                WITH bumped AS (
                    UPDATE tnt_market.market_campaigns
                       SET usage_count = usage_count + 1, updated_at = now()
                     WHERE id = :campaign AND (max_usage <= 0 OR usage_count < max_usage)
                 RETURNING id)
                INSERT INTO tnt_market.market_campaign_usages (campaign_id, client_id, order_id)
                SELECT id, :client, :order FROM bumped""")
                .bind("campaign", campaignId.value()).bind("client", clientId).bind("order", orderId)
                .fetch().rowsUpdated()
                .map(rows -> rows > 0 ? UsageOutcome.CONSUMED : UsageOutcome.EXHAUSTED)
                .onErrorResume(org.springframework.dao.DuplicateKeyException.class,
                        e -> Mono.just(UsageOutcome.ALREADY_USED_BY_CLIENT));
    }

    @Override
    public Mono<Boolean> releaseUsage(java.util.UUID orderId) {
        return db.sql("""
                WITH gone AS (
                    DELETE FROM tnt_market.market_campaign_usages WHERE order_id = :order RETURNING campaign_id)
                UPDATE tnt_market.market_campaigns c
                   SET usage_count = GREATEST(c.usage_count - 1, 0), updated_at = now()
                  FROM gone WHERE c.id = gone.campaign_id""")
                .bind("order", orderId).fetch().rowsUpdated().map(rows -> rows > 0);
    }

    @Override
    public Mono<Void> delete(CampaignId id) {
        return r2dbcRepository.deleteById(id.value());
    }
}
