package com.yowyob.tiibntick.core.marketback.application.port.in.command;

import com.yowyob.tiibntick.core.marketback.domain.model.CampaignType;
import com.yowyob.tiibntick.core.marketback.domain.model.DiscountType;
import com.yowyob.tiibntick.core.marketback.domain.model.ProviderType;
import com.yowyob.tiibntick.core.marketback.domain.model.ServiceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Command — admin creates a promotional campaign.
 * @author MANFOUO Braun
 */
public record CreateCampaignCommand(
        @NotBlank String tenantId,
        @NotNull UUID adminId,
        @NotBlank String name,
        String description,
        @NotNull CampaignType type,
        @NotNull DiscountType discountType,
        double discountValue,
        long maxDiscountXaf,
        long minimumOrderXaf,
        boolean applyToAll,
        List<UUID> targetListingIds,
        List<ServiceType> targetServiceTypes,
        List<ProviderType> targetProviderTypes,
        LocalDateTime startDate,
        LocalDateTime endDate,
        int maxUsage,
        String promoCode
) {

    /** The same command for the tenant of the authenticated caller (audit 2026-12-25, LMA-002): the body's tenant is never trusted. */
    public CreateCampaignCommand withTenantId(String tenantId) {
        return new CreateCampaignCommand(tenantId, adminId, name, description, type, discountType, discountValue, maxDiscountXaf, minimumOrderXaf, applyToAll, targetListingIds, targetServiceTypes, targetProviderTypes, startDate, endDate, maxUsage, promoCode);
    }

    /** The same command created by this account (the creator is the authenticated caller, never the body's {@code adminId}). */
    public CreateCampaignCommand withAdminId(UUID adminId) {
        return new CreateCampaignCommand(tenantId, adminId, name, description, type, discountType, discountValue, maxDiscountXaf, minimumOrderXaf, applyToAll, targetListingIds, targetServiceTypes, targetProviderTypes, startDate, endDate, maxUsage, promoCode);
    }
}
