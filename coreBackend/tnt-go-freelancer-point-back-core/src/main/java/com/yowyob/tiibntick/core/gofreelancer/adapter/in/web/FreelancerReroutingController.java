package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.ManualRerouteRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.service.FreelancerReroutingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;

import java.util.UUID;

/**
 * REST controller for rerouting a freelancer during an active delivery.
 *
 * <p>The reroute is scoped to an existing delivery that must be in {@code IN_TRANSIT} status.</p>
 */
@RestController
@RequestMapping("/api/v1/deliveries")
@RequiredArgsConstructor
public class FreelancerReroutingController {

    private final FreelancerReroutingService reroutingService;
    /** Audit F1 (GOFPM-007): a reroute is requested by a party of the delivery or by staff. */
    private final com.yowyob.tiibntick.core.gofreelancer.application.service.DeliveryStatusApplicationService access;

    static final int MAX_REASON = 200;

    /**
     * Triggers a manual reroute for a delivery currently in transit.
     *
     * @param deliveryId the delivery UUID to reroute
     * @param request    the reroute details (tenantId, newRouteId, reason)
     * @return 202 Accepted when the reroute alert has been dispatched
     */
    @PostMapping("/{deliveryId}/reroute")
    public Mono<ResponseEntity<Void>> rerouteDelivery(
            @PathVariable UUID deliveryId,
            @Valid @RequestBody ManualRerouteRequestDTO request,
            @CurrentUser TntSecurityContext securityContext) {

        String reason = request.getReason() == null ? null
                : request.getReason().replaceAll("\\p{Cntrl}", " ").strip();
        if (reason != null && reason.length() > MAX_REASON) {
            reason = reason.substring(0, MAX_REASON);
        }
        String boundedReason = reason;
        return access.assertCallerCanReadDelivery(deliveryId, securityContext)
                .then(Mono.defer(() -> reroutingService.rerouteDelivery(
                        deliveryId,
                        securityContext.tenantId().toString(),
                        request.getNewRouteId(),
                        boundedReason)))
                .then(Mono.just(ResponseEntity.status(HttpStatus.ACCEPTED).build()));
    }
}
