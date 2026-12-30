package com.yowyob.tiibntick.core.marketback.application.port.out;

import com.yowyob.tiibntick.core.marketback.domain.model.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Outbound port — MarketCampaign persistence contract.
 * @author MANFOUO Braun
 */
public interface IMarketCampaignRepository {
    Mono<MarketCampaign> save(MarketCampaign campaign);
    Mono<MarketCampaign> findById(CampaignId id);
    Flux<MarketCampaign> findActiveCampaigns(String tenantId);
    Mono<MarketCampaign> findByPromoCode(String promoCode, String tenantId);
    Flux<MarketCampaign> findByTenantId(String tenantId);
    Mono<Void> delete(CampaignId id);

    /** The campaigns of a provider (D-360). */
    Flux<MarketCampaign> findByProviderId(java.util.UUID providerId, String tenantId);

    /** Outcome of {@link #consumeUsage}. */
    enum UsageOutcome { CONSUMED, EXHAUSTED, ALREADY_USED_BY_CLIENT }

    /**
     * Takes one use of the campaign for this client, atomically (D-360): the counter is bumped only while it is below
     * {@code max_usage} (0 = unlimited), and the client's use is recorded once (one per client), in one statement, so
     * two orders racing for the last use cannot both get it. Joins the caller's transaction.
     */
    Mono<UsageOutcome> consumeUsage(CampaignId campaignId, java.util.UUID clientId, java.util.UUID orderId);

    /** Gives back the use an order took (the order was cancelled before it was paid); idempotent. */
    Mono<Boolean> releaseUsage(java.util.UUID orderId);
}
