package com.yowyob.tiibntick.core.delivery.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.delivery.application.port.in.MarketAdminUseCase;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import com.yowyob.tiibntick.core.delivery.application.port.out.MarketAdminQueryPort.ParcelFilter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Platform administration of the parcels of every tenant (TNT_ADMIN). A parcel carries the tracking code (D-136); its
 * tenant is the one of its current delivery, or of the latest one, because {@code tnt_parcels} has no tenant column.
 */
@RestController
@RequestMapping("/api/v1/admin/parcels")
@Tag(name = "Parcel administration", description = "TNT_ADMIN view and actions on parcels of any tenant")
public class ParcelAdminController {

    /** Body of an action: the reason is mandatory. */
    public record ActionRequest(@Size(max = TntInputLimits.LONG_TEXT) String reason) {
    }

    private final MarketAdminUseCase market;

    public ParcelAdminController(MarketAdminUseCase market) {
        this.market = market;
    }

    @Operation(summary = "Parcels of every tenant (TNT_ADMIN)",
            description = "Newest first, 100 per page at most, X-Total-Count = total behind the filters. Filters: "
                    + "status, trackingCode (exact, any case), q (code, designation, recipient), tenantId, "
                    + "custodyHubId, disputed.")
    @GetMapping
    @RequirePermission(resource = "parcel-admin", action = "read")
    public Mono<ResponseEntity<List<Map<String, Object>>>> list(
            @RequestParam(required = false) String status, @RequestParam(required = false) String trackingCode,
            @RequestParam(required = false) String q, @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) UUID custodyHubId, @RequestParam(required = false) Boolean disputed,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return market.parcels(new ParcelFilter(status, trackingCode, q, tenantId, custodyHubId, disputed, null),
                page, size).map(AdminPages::ok);
    }

    @Operation(summary = "Counts of parcels by status and of blocked returns (TNT_ADMIN)")
    @GetMapping("/stats")
    @RequirePermission(resource = "parcel-admin", action = "read")
    public Mono<Map<String, Object>> stats() {
        return market.parcelStats();
    }

    @Operation(summary = "Support queue (TNT_ADMIN)",
            description = "type = RETURN_BLOCKED (parcels at the failed-return limit), RETURN_GUARANTEE "
                    + "(NOT_HANDLED or FAILED guarantee) or UNPUBLISHED_RETURN_DRAFT (spec 5.5.1).")
    @GetMapping("/support-queue")
    @RequirePermission(resource = "parcel-admin", action = "read")
    public Mono<ResponseEntity<List<Map<String, Object>>>> supportQueue(
            @RequestParam String type, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return market.supportQueue(type, page, size).map(AdminPages::ok);
    }

    @Operation(summary = "One parcel with its deliveries and the actions allowed (TNT_ADMIN)")
    @GetMapping("/{parcelId}")
    @RequirePermission(resource = "parcel-admin", action = "read")
    public Mono<Map<String, Object>> get(@PathVariable UUID parcelId) {
        return market.parcel(parcelId);
    }

    @Operation(summary = "Action on a parcel (TNT_ADMIN)",
            description = "action = order_return | declare_lost | declare_damaged. Only the transitions of the "
                    + "parcel's table: they are the ruling of its open dispute, so the call answers 409 "
                    + "RESOLVE_THROUGH_DISPUTE with the dispute to rule on. The reason is mandatory.")
    @PostMapping("/{parcelId}/actions/{action}")
    @RequirePermission(resource = "parcel-admin", action = "manage")
    public Mono<Map<String, Object>> act(@PathVariable UUID parcelId, @PathVariable String action,
                                         @Valid @RequestBody(required = false) ActionRequest body) {
        return market.parcelAction(parcelId, action, body == null ? null : body.reason());
    }
}
