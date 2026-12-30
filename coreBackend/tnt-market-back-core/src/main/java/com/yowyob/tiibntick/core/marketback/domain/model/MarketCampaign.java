package com.yowyob.tiibntick.core.marketback.domain.model;

import com.yowyob.tiibntick.core.marketback.domain.exception.MarketDomainException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Aggregate Root — MarketCampaign (Promotional campaign on Market).
 * @author MANFOUO Braun
 */
public class MarketCampaign {

    private final CampaignId id;
    private final String tenantId;
    private UUID adminId;
    private String name;
    private String description;
    private CampaignType type;
    private CampaignScope targetScope;
    private DiscountRule discount;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private CampaignStatus status;
    private int usageCount;
    private int maxUsage;
    private String promoCode;
    /** The provider whose offers the campaign covers; {@code null} for a platform campaign (D-360). */
    private UUID providerId;
    private DiscountFunding fundedBy = DiscountFunding.PLATFORM;

    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static MarketCampaign create(String tenantId, UUID adminId, String name,
            CampaignType type, DiscountRule discount, CampaignScope scope,
            LocalDateTime startDate, LocalDateTime endDate, int maxUsage, String promoCode) {
        return new MarketCampaign(tenantId, adminId, name, type, discount, scope, startDate, endDate, maxUsage, promoCode);
    }

    /**
     * A campaign of a provider (D-360): it covers only that provider's offers and the discount is at the provider's
     * expense, the commission of the platform being left whole.
     */
    public static MarketCampaign createForProvider(String tenantId, UUID providerId, String name,
            CampaignType type, DiscountRule discount, CampaignScope scope,
            LocalDateTime startDate, LocalDateTime endDate, int maxUsage, String promoCode) {
        MarketCampaign c = new MarketCampaign(tenantId, providerId, name, type, discount, scope, startDate, endDate,
                maxUsage, promoCode);
        c.providerId = providerId;
        c.fundedBy = DiscountFunding.PROVIDER;
        return c;
    }

    private MarketCampaign(String tenantId, UUID adminId, String name, CampaignType type,
            DiscountRule discount, CampaignScope scope, LocalDateTime startDate,
            LocalDateTime endDate, int maxUsage, String promoCode) {
        this.id = CampaignId.generate();
        this.tenantId = tenantId;
        this.adminId = adminId;
        this.name = name;
        this.type = type;
        this.discount = discount;
        this.targetScope = scope;
        this.startDate = startDate;
        this.endDate = endDate;
        this.maxUsage = maxUsage;
        this.promoCode = promoCode;
        this.status = CampaignStatus.DRAFT;
        this.usageCount = 0;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    private Money budget;
    private Money spentAmount;

    MarketCampaign() {
        this.id = null; this.tenantId = null; this.adminId = null; this.createdAt = null;
    }

    /** Reconstitutes a MarketCampaign from its persisted state. */
    public static MarketCampaign reconstitute(
            CampaignId id, String tenantId, String name, String description,
            CampaignType campaignType, CampaignStatus status,
            DiscountRule discountRule, CampaignScope scope,
            Money budget, Money spentAmount,
            LocalDateTime startDate, LocalDateTime endDate,
            LocalDateTime createdAt, LocalDateTime updatedAt) {
        return new MarketCampaign(id, tenantId, name, description, campaignType, status,
                discountRule, scope, budget, spentAmount, startDate, endDate, createdAt, updatedAt);
    }

    /** Reconstitutes with the promo code, administrator and usage counters (audit 2026-12-25, LMA-010). */
    public static MarketCampaign reconstitute(
            CampaignId id, String tenantId, String name, String description,
            CampaignType campaignType, CampaignStatus status,
            DiscountRule discountRule, CampaignScope scope,
            Money budget, Money spentAmount,
            LocalDateTime startDate, LocalDateTime endDate,
            LocalDateTime createdAt, LocalDateTime updatedAt,
            UUID adminId, String promoCode, int maxUsage, int usageCount) {
        MarketCampaign c = reconstitute(id, tenantId, name, description, campaignType, status, discountRule, scope,
                budget, spentAmount, startDate, endDate, createdAt, updatedAt);
        c.adminId = adminId;
        c.promoCode = promoCode;
        c.maxUsage = maxUsage;
        c.usageCount = usageCount;
        return c;
    }

    private MarketCampaign(
            CampaignId id, String tenantId, String name, String description,
            CampaignType campaignType, CampaignStatus status,
            DiscountRule discountRule, CampaignScope scope,
            Money budget, Money spentAmount,
            LocalDateTime startDate, LocalDateTime endDate,
            LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.tenantId = tenantId;
        this.adminId = null;
        this.name = name;
        this.description = description;
        this.type = campaignType;
        this.status = status;
        this.discount = discountRule;
        this.targetScope = scope;
        this.budget = budget;
        this.spentAmount = spentAmount;
        this.startDate = startDate;
        this.endDate = endDate;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /** Restores the owner and the funding of a stored campaign. */
    public MarketCampaign withOwner(UUID providerId, DiscountFunding fundedBy) {
        this.providerId = providerId;
        this.fundedBy = fundedBy == null ? DiscountFunding.PLATFORM : fundedBy;
        return this;
    }

    public void activate() {
        if (status == CampaignStatus.TERMINATED || status == CampaignStatus.EXPIRED) {
            throw new MarketDomainException("Cannot activate a terminated or expired campaign.");
        }
        this.status = CampaignStatus.ACTIVE;
        this.updatedAt = LocalDateTime.now();
    }

    public void pause() {
        this.status = CampaignStatus.PAUSED;
        this.updatedAt = LocalDateTime.now();
    }

    public void terminate() {
        this.status = CampaignStatus.TERMINATED;
        this.updatedAt = LocalDateTime.now();
    }

    public void recordUsage() {
        this.usageCount++;
        if (maxUsage > 0 && usageCount >= maxUsage) {
            this.status = CampaignStatus.EXPIRED;
        }
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isActiveAt(LocalDateTime moment) {
        return status == CampaignStatus.ACTIVE
                && (startDate == null || !moment.isBefore(startDate))
                && (endDate == null || !moment.isAfter(endDate));
    }

    public boolean canBeUsed() {
        return isActiveAt(LocalDateTime.now())
                && (maxUsage <= 0 || usageCount < maxUsage);
    }

    /**
     * Whether the campaign covers an order of this provider for this listing and, when known, this service type (D-360):
     * a provider's campaign only covers that provider; the scope then narrows by listing and service type.
     */
    public boolean covers(UUID orderProviderId, MarketListingId listingId, ServiceType serviceType) {
        if (providerId != null && !providerId.equals(orderProviderId)) {
            return false;
        }
        if (targetScope == null) {
            return providerId != null;
        }
        if (!targetScope.applyToAll()
                && (listingId == null || targetScope.targetListingIds() == null
                || !targetScope.targetListingIds().contains(listingId))) {
            return false;
        }
        List<ServiceType> types = targetScope.targetServiceTypes();
        return serviceType == null || types == null || types.isEmpty() || types.contains(serviceType);
    }

    public boolean applicableToListing(MarketListingId listingId) {
        return targetScope != null && targetScope.includes(listingId);
    }

    public Money computeDiscount(Money orderAmount) {
        return discount.apply(orderAmount);
    }

    public CampaignId getId() { return id; }
    public String getTenantId() { return tenantId; }
    public UUID getAdminId() { return adminId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public CampaignType getType() { return type; }
    public CampaignType getCampaignType() { return type; }   // alias
    public CampaignScope getTargetScope() { return targetScope; }
    public CampaignScope getScope() { return targetScope; }  // alias
    public DiscountRule getDiscount() { return discount; }
    public DiscountRule getDiscountRule() { return discount; } // alias
    public Money getBudget() { return budget; }
    public Money getSpentAmount() { return spentAmount; }
    public LocalDateTime getStartDate() { return startDate; }
    public LocalDateTime getEndDate() { return endDate; }
    public CampaignStatus getStatus() { return status; }
    public int getUsageCount() { return usageCount; }
    public int getMaxUsage() { return maxUsage; }
    public String getPromoCode() { return promoCode; }
    public UUID getProviderId() { return providerId; }
    public DiscountFunding getFundedBy() { return fundedBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
