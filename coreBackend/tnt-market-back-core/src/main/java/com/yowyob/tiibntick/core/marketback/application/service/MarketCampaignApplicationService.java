package com.yowyob.tiibntick.core.marketback.application.service;

import com.yowyob.tiibntick.core.marketback.application.security.MarketOwnership;
import com.yowyob.tiibntick.core.marketback.application.security.MarketPermission;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketCampaignUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.CreateCampaignCommand;
import com.yowyob.tiibntick.core.marketback.application.port.in.result.MarketCampaignResponse;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketCampaignRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketEventPublisher;
import com.yowyob.tiibntick.core.marketback.domain.exception.MarketDomainException;
import com.yowyob.tiibntick.core.marketback.domain.model.CampaignId;
import com.yowyob.tiibntick.core.marketback.domain.model.CampaignScope;
import com.yowyob.tiibntick.core.marketback.domain.model.DiscountRule;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketCampaign;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketListingId;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketListingRepository;
import com.yowyob.tiibntick.core.marketback.application.security.MarketAccess;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * Application service — promotional campaign lifecycle (create, activate,
 * pause, terminate) and promo code validation.
 *
 * @author MANFOUO Braun
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MarketCampaignApplicationService implements IManageMarketCampaignUseCase {

    private final MarketOwnership ownership;
    private final IMarketCampaignRepository campaignRepository;
    private final IMarketEventPublisher eventPublisher;
    private final MarketAccess access;
    private final IMarketListingRepository listingRepository;

    // NOTE(market-migration): no genuine external integration point found for
    // MarketCampaign. It is pure marketing/discount configuration (name, type,
    // DiscountRule, CampaignScope, dates, promo code, usage counters) scoped
    // entirely to listings/service-types/provider-types already known within
    // this module — nothing here references an actor, organization, media
    // asset, or third-party client. tnt-notify-core was considered (e.g.
    // broadcasting "new campaign" notifications) but there is no subscriber/
    // audience list on this aggregate to notify, so wiring it would be a
    // contrived, one-way fire-and-forget with no real recipient targeting.
    // Left unwired rather than forcing a call that doesn't do anything useful.

    /**
     * Creates a campaign (D-360). An administrator creates a platform campaign (the discount is at the platform's
     * expense). Any other caller creates a campaign of the provider they act for ({@code adminId} names that provider):
     * it only covers that provider's own offers, the discount is at the provider's expense and the platform commission
     * is not reduced. A provider cannot target another provider's listings.
     */
    @Override
    @MarketPermission(resource = "market-campaign", action = "write")
    public Mono<MarketCampaignResponse> createCampaign(CreateCampaignCommand command) {
        log.debug("Creating campaign name={} tenant={}", command.name(), command.tenantId());
        DiscountRule discountRule = new DiscountRule(command.discountType(), command.discountValue(),
                command.maxDiscountXaf(), command.minimumOrderXaf());
        List<MarketListingId> targetListingIds = command.targetListingIds() == null ? null
                : command.targetListingIds().stream().map(MarketListingId::of).toList();
        CampaignScope scope = new CampaignScope(command.applyToAll(), targetListingIds,
                command.targetServiceTypes(), command.targetProviderTypes());
        return access.isPlatformAdmin().flatMap(admin -> {
            if (Boolean.TRUE.equals(admin)) {
                return Mono.just(MarketCampaign.create(command.tenantId(), command.adminId(), command.name(),
                        command.type(), discountRule, scope, command.startDate(), command.endDate(),
                        command.maxUsage(), command.promoCode()));
            }
            return ownership.requireActor(command.adminId(), command.tenantId())
                    .then(requireOwnListings(command.adminId(), targetListingIds, command.tenantId()))
                    .thenReturn(MarketCampaign.createForProvider(command.tenantId(), command.adminId(), command.name(),
                            command.type(), discountRule, scope, command.startDate(), command.endDate(),
                            command.maxUsage(), command.promoCode()));
        }).flatMap(campaign -> campaignRepository.save(campaign))
                .flatMap(saved -> ownership.recordOwner(MarketOwnership.CAMPAIGN, saved.getId().value(), command.tenantId()).thenReturn(saved))
                .map(this::toResponse);
    }

    private Mono<Void> requireOwnListings(UUID providerId, List<MarketListingId> listings, String tenantId) {
        if (listings == null || listings.isEmpty()) {
            return Mono.empty();
        }
        return reactor.core.publisher.Flux.fromIterable(listings)
                .concatMap(id -> listingRepository.findById(id, tenantId)
                        .filter(l -> providerId.equals(l.getProviderId()))
                        .switchIfEmpty(Mono.error(new MarketDomainException(
                                "A provider's campaign can only target the provider's own listings: " + id.value()))))
                .then();
    }

    @Override
    @MarketPermission(resource = "market-campaign", action = "write")
    public Mono<MarketCampaignResponse> activateCampaign(UUID campaignId, String tenantId) {
        return inTenant(campaignId, tenantId)
                .flatMap(c -> ownership.requireOwner(MarketOwnership.CAMPAIGN, campaignId, c.getAdminId()).thenReturn(c))
                .flatMap(campaign -> {
                    campaign.activate();
                    return campaignRepository.save(campaign);
                })
                .map(this::toResponse);
    }

    @Override
    @MarketPermission(resource = "market-campaign", action = "write")
    public Mono<MarketCampaignResponse> pauseCampaign(UUID campaignId, String tenantId) {
        return inTenant(campaignId, tenantId)
                .flatMap(c -> ownership.requireOwner(MarketOwnership.CAMPAIGN, campaignId, c.getAdminId()).thenReturn(c))
                .flatMap(campaign -> {
                    campaign.pause();
                    return campaignRepository.save(campaign);
                })
                .map(this::toResponse);
    }

    @Override
    @MarketPermission(resource = "market-campaign", action = "write")
    public Mono<MarketCampaignResponse> terminateCampaign(UUID campaignId, String tenantId) {
        return inTenant(campaignId, tenantId)
                .flatMap(c -> ownership.requireOwner(MarketOwnership.CAMPAIGN, campaignId, c.getAdminId()).thenReturn(c))
                .flatMap(campaign -> {
                    campaign.terminate();
                    return campaignRepository.save(campaign);
                })
                .map(this::toResponse);
    }

    @Override
    public Mono<MarketCampaignResponse> validatePromoCode(String code, UUID orderId, String tenantId) {
        return campaignRepository.findByPromoCode(code, tenantId)
                .switchIfEmpty(Mono.error(new MarketDomainException("Invalid promo code: " + code)))
                .filter(MarketCampaign::canBeUsed)
                .switchIfEmpty(Mono.error(new MarketDomainException("Promo code not usable: " + code)))
                .map(this::toResponse);
    }

    @Override
    public Mono<MarketCampaignResponse> getCampaign(UUID campaignId, String tenantId) {
        // audit 2026-12-25 (LMA-003): an active campaign is public to the tenant's users; a draft, paused or ended one,
        // with its promo code, only to its owner or an administrator
        return inTenant(campaignId, tenantId)
                .flatMap(c -> c.getStatus() == com.yowyob.tiibntick.core.marketback.domain.model.CampaignStatus.ACTIVE
                        ? Mono.just(c)
                        : ownership.requireOwner(MarketOwnership.CAMPAIGN, campaignId, c.getAdminId()).thenReturn(c))
                .map(this::toResponse);
    }

    @Override
    public Flux<MarketCampaignResponse> getActiveCampaigns(String tenantId) {
        return campaignRepository.findActiveCampaigns(tenantId).map(this::toResponse);
    }

    @Override
    public Flux<MarketCampaignResponse> getAllCampaigns(String tenantId) {
        return campaignRepository.findByTenantId(tenantId).map(this::toResponse);
    }

    /** The campaign of this tenant; one of another tenant is as good as unknown (LMA-002). */
    private Mono<MarketCampaign> inTenant(UUID campaignId, String tenantId) {
        return campaignRepository.findById(CampaignId.of(campaignId))
                .filter(c -> tenantId == null || tenantId.equals(c.getTenantId()))
                .switchIfEmpty(Mono.error(new MarketDomainException("Campaign not found: " + campaignId)));
    }

    private MarketCampaignResponse toResponse(MarketCampaign campaign) {
        DiscountRule discount = campaign.getDiscount();
        return new MarketCampaignResponse(
                campaign.getId().value(), campaign.getTenantId(), campaign.getName(), campaign.getType(), campaign.getStatus(),
                discount != null ? discount.discountType() : null, discount != null ? discount.value() : 0.0,
                campaign.getPromoCode(), campaign.getUsageCount(), campaign.getMaxUsage(),
                campaign.getStartDate(), campaign.getEndDate(), campaign.getCreatedAt(),
                campaign.getProviderId(), campaign.getFundedBy() == null ? null : campaign.getFundedBy().name());
    }
}
