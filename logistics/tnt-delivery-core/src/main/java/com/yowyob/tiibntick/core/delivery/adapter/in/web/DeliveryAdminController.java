package com.yowyob.tiibntick.core.delivery.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryLifecycleUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Support actions of the platform administrators (TNT_ADMIN) on deliveries of any tenant. The tenant routes stay
 * limited to the tenant of the caller's token (D-178); this one is explicit, narrow and audited (D-179).
 */
@RestController
@RequestMapping("/api/v1/admin/deliveries")
@Tag(name = "Delivery administration", description = "TNT_ADMIN support actions on deliveries of any tenant")
public class DeliveryAdminController {

    private final DeliveryLifecycleUseCase lifecycle;
    private final com.yowyob.tiibntick.core.delivery.application.port.in.MarketAdminUseCase market;

    public DeliveryAdminController(DeliveryLifecycleUseCase lifecycle,
                                   com.yowyob.tiibntick.core.delivery.application.port.in.MarketAdminUseCase market) {
        this.lifecycle = lifecycle;
        this.market = market;
    }

    @Operation(summary = "Deliveries of every tenant (TNT_ADMIN)",
            description = "Newest first, 100 per page at most. Every filter is optional.")
    @GetMapping
    @PreAuthorize("hasRole('TNT_ADMIN')")
    public Mono<java.util.List<java.util.Map<String, Object>>> list(
            @RequestParam(required = false) String status, @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) UUID senderId, @RequestParam(required = false) UUID deliveryPersonId,
            @RequestParam(required = false) String trackingCode,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return market.deliveries(status, tenantId, senderId, deliveryPersonId, trackingCode, page, size);
    }

    @Operation(summary = "One delivery of any tenant (TNT_ADMIN)")
    @GetMapping("/{deliveryId}")
    @PreAuthorize("hasRole('TNT_ADMIN')")
    public Mono<java.util.Map<String, Object>> get(@PathVariable UUID deliveryId) {
        return market.delivery(deliveryId);
    }

    @Operation(summary = "Counts of announcements and deliveries by status, all tenants (TNT_ADMIN)")
    @GetMapping("/stats")
    @PreAuthorize("hasRole('TNT_ADMIN')")
    public Mono<java.util.Map<String, Object>> stats() {
        return market.stats();
    }

    @Operation(summary = "Cancel a delivery of any tenant (TNT_ADMIN)",
            description = "Same state rules as the tenant cancel route (a delivery that has moved on answers 409). "
                    + "The reason is mandatory; the administrator and the delivery's tenant are audited.")
    @PostMapping("/{deliveryId}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('TNT_ADMIN')")
    public Mono<Void> cancel(@PathVariable UUID deliveryId,
                             @Parameter(hidden = true) @CurrentUser TntUserIdentity admin,
                             @RequestParam String reason) {
        return lifecycle.cancelDeliveryAsPlatformAdmin(deliveryId, admin.userId(), reason).then();
    }
}
