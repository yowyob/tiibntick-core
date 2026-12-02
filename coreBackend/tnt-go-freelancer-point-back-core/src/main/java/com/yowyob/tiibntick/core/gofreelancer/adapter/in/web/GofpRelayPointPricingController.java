package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.GofpRelayPointPricingDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.GofpRelayPointPricingUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Pricing (storage/handling fees) for a Point Relais. See
 * {@link com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointPricing}'s
 * javadoc for why this lives in its own table rather than the pre-existing
 * {@code RelayPointPricingPolicy} (FK'd to the vehicle {@code logistics} table,
 * a naming collision).
 *
 * @author MANFOUO BRAUN
 */
@RestController
@RequestMapping("/api/v1/gofp/relay-point-profiles")
@RequiredArgsConstructor
public class GofpRelayPointPricingController {

    private final GofpRelayPointPricingUseCase pricingUseCase;

    @GetMapping("/{id}/pricing")
    public Mono<ResponseEntity<GofpRelayPointPricingDTO>> getPricing(@PathVariable("id") UUID relayPointId) {
        return pricingUseCase.getPricing(relayPointId)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/pricing")
    public Mono<GofpRelayPointPricingDTO> upsertPricing(
            @PathVariable("id") UUID relayPointId,
            @Valid @RequestBody GofpRelayPointPricingDTO request) {
        return pricingUseCase.upsertPricing(relayPointId, request);
    }
}
