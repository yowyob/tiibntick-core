package com.yowyob.tiibntick.core.marketback.application.port.in.command;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Command — initiate a merchant contract negotiation.
 * @author MANFOUO Braun
 */
public record InitContractNegotiationCommand(
        @NotNull String tenantId,
        @NotNull UUID merchantId,
        @NotNull UUID providerId,
        @NotNull UUID listingId,
        double baseDiscountPct,
        int minMonthlyOrders,
        int maxMonthlyOrders,
        int paymentTermDays,
        String specialConditions,
        LocalDate startDate,
        LocalDate endDate,
        boolean renewalOption,
        List<VolumeTierDto> volumeTiers
) {
    public record VolumeTierDto(int minOrders, int maxOrders, double discountPct, long flatRateXaf) {}
    /** The same command for the tenant of the authenticated caller (audit 2026-12-25, LMA-002): the body's tenant is never trusted. */
    public InitContractNegotiationCommand withTenantId(String tenantId) {
        return new InitContractNegotiationCommand(tenantId, merchantId, providerId, listingId, baseDiscountPct, minMonthlyOrders, maxMonthlyOrders, paymentTermDays, specialConditions, startDate, endDate, renewalOption, volumeTiers);
    }
}
