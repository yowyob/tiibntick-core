package com.yowyob.tiibntick.core.agency.org.hubops.adapter.in.web;

import com.yowyob.tiibntick.common.api.ApiResponse;
import com.yowyob.tiibntick.core.agency.org.hubops.adapter.in.web.dto.HubOccupancyResponse;
import com.yowyob.tiibntick.core.agency.org.hubops.adapter.in.web.dto.HubParcelResponse;
import com.yowyob.tiibntick.core.agency.org.hubops.application.service.HubOccupancyService;
import com.yowyob.tiibntick.core.agency.org.hubops.application.service.HubParcelExpiryService;
import com.yowyob.tiibntick.core.agency.org.hubops.application.service.HubParcelService;
import com.yowyob.tiibntick.core.agency.org.application.service.AgencyAccessGuard;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;

@Tag(name = "Agency ERP Hub Operations", description = "Relay hub parcel deposit and withdrawal")
@RestController
@RequiredArgsConstructor
public class HubParcelController {

    private final HubParcelService hubParcelService;
    private final HubOccupancyService hubOccupancyService;
    private final HubParcelExpiryService hubParcelExpiryService;
    private final AgencyAccessGuard agencyAccess;

    // D-363 (audit LMA-021): a permission on every route, and the caller belongs to the agency that owns the hub
    @GetMapping("/api/v1/tenants/{tenantId}/agency-registry/hubs/{hubId}/parcels")
    @RequirePermission(resource = "hub", action = "read")
    @Operation(summary = "List parcels at a relay hub")
    public Mono<ApiResponse<List<HubParcelResponse>>> list(
            @PathVariable UUID tenantId, @PathVariable UUID hubId) {
        return agencyAccess.requireHubMember(tenantId, hubId)
                .then(Mono.defer(() -> hubParcelService.listByHub(tenantId, hubId).collectList()))
                .map(ApiResponse::success);
    }

    @PostMapping("/api/v1/tenants/{tenantId}/agency-registry/hubs/{hubId}/parcels/deposit")
    @RequirePermission(resource = "delivery", action = "confirm")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Deposit parcel at hub (orchestrates inventory-core)")
    public Mono<ApiResponse<HubParcelResponse>> deposit(
            @PathVariable UUID tenantId,
            @PathVariable UUID hubId,
            @RequestBody DepositParcelRequest body,
            @io.swagger.v3.oas.annotations.Parameter(hidden = true) @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return agencyAccess.requireHubMember(tenantId, hubId)
                .then(Mono.defer(() -> hubParcelService.deposit(new HubParcelService.DepositInput(
                        tenantId, hubId, body.missionId(), body.trackingCode(), body.packageId(),
                        body.depositedByActorId(), body.depositedByLabel(),
                        body.overrideReason(), ctx != null ? ctx.userId() : null))))
                .map(ApiResponse::success);
    }

    @PostMapping("/api/v1/tenants/{tenantId}/agency-registry/hub-parcels/{trackingCode}/withdraw")
    @PreAuthorize("isAuthenticated()")
    @RequirePermission(resource = "delivery", action = "confirm")
    @Operation(summary = "Withdraw parcel from hub")
    public Mono<ApiResponse<HubParcelResponse>> withdraw(
            @PathVariable UUID tenantId,
            @PathVariable String trackingCode,
            @RequestBody WithdrawParcelRequest body,
            @io.swagger.v3.oas.annotations.Parameter(hidden = true) @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return hubParcelService.hubOfParcel(tenantId, trackingCode)
                .flatMap(hubId -> agencyAccess.requireHubMember(tenantId, hubId))
                .then(Mono.defer(() -> hubParcelService.withdraw(new HubParcelService.WithdrawInput(
                        tenantId, trackingCode, body.withdrawnBy(), body.identityVerified(),
                        body.pickedUpByActorId(), body.overrideReason(), ctx != null ? ctx.userId() : null))))
                .map(ApiResponse::success);
    }

    @GetMapping("/api/v1/tenants/{tenantId}/agency-registry/hubs/{hubId}/occupancy")
    @RequirePermission(resource = "hub", action = "occupancy")
    @Operation(summary = "Hub occupancy snapshot (optionally synced from inventory-core)")
    public Mono<ApiResponse<HubOccupancyResponse>> occupancy(
            @PathVariable UUID tenantId, @PathVariable UUID hubId) {
        return agencyAccess.requireHubMember(tenantId, hubId)
                .then(Mono.defer(() -> hubOccupancyService.getOccupancy(tenantId, hubId)))
                .map(ApiResponse::success);
    }

    @PostMapping("/api/v1/tenants/{tenantId}/agency-registry/hubs/expired/process")
    @PreAuthorize("isAuthenticated()")
    @RequirePermission(resource = "hub", action = "manage")
    @Operation(summary = "Process expired hub parcels for tenant")
    public Mono<ApiResponse<ExpiredProcessResult>> processExpired(@PathVariable UUID tenantId) {
        return hubParcelExpiryService.processExpired(tenantId)
                .map(count -> new ExpiredProcessResult(count))
                .map(ApiResponse::success);
    }

    public record ExpiredProcessResult(int processedCount, int processed, String message) {
        public ExpiredProcessResult(int count) {
            this(count, count, count + " colis expiré(s) traité(s).");
        }
    }

    public record DepositParcelRequest(
            UUID missionId,
            String trackingCode,
            UUID packageId,
            UUID depositedByActorId,
            String depositedByLabel,
            /** D-374 / D-379: counter staff passes a closed or a full relay with a reason (3-500 characters), logged. */
            String overrideReason) {
        public DepositParcelRequest(UUID missionId, String trackingCode, UUID packageId, UUID depositedByActorId,
                                    String depositedByLabel) {
            this(missionId, trackingCode, packageId, depositedByActorId, depositedByLabel, null);
        }
    }

    public record WithdrawParcelRequest(
            String withdrawnBy, boolean identityVerified, UUID pickedUpByActorId,
            /** D-374: counter staff passes a closed relay with a reason (3-500 characters), logged. */
            String overrideReason) {
        public WithdrawParcelRequest(String withdrawnBy, boolean identityVerified, UUID pickedUpByActorId) {
            this(withdrawnBy, identityVerified, pickedUpByActorId, null);
        }
    }
}
