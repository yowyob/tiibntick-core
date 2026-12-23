package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.RelayPointPricingDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.RelayPointPricingUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayPointAccessGuard;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayPointPricingPolicy;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Tariff of a relay point (storage per day, per kg, per m³, grace period, penalty, surcharges, base fee). It is the
 * tariff {@code POST /api/pricing/calculate/logistics/{id}} reads. Reserved to the owner of the relay point and to
 * the platform staff: 403 otherwise, 404 unknown relay point.
 */
@RestController
@RequestMapping("/api/v1/gofp/relay-point-profiles")
@RequiredArgsConstructor
public class RelayPointPricingController {

    private final RelayPointPricingUseCase pricing;
    private final RelayPointAccessGuard guard;

    @GetMapping("/{id}/pricing")
    public Mono<ResponseEntity<RelayPointPricingDTO>> getPricing(
            @PathVariable UUID id,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return guard.requireOnPoint(id, ctx, a -> a.hasPermission("relay-point", "read"))
                .flatMap(rp -> pricing.getPolicy(rp.getId()))
                .map(p -> ResponseEntity.ok(toDto(p)))
                .defaultIfEmpty(ResponseEntity.notFound().build())
                .onErrorResume(IllegalArgumentException.class, e -> Mono.just(ResponseEntity.notFound().build()));
    }

    @PutMapping("/{id}/pricing")
    public Mono<ResponseEntity<RelayPointPricingDTO>> upsertPricing(
            @PathVariable UUID id,
            @Valid @RequestBody RelayPointPricingDTO body,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return guard.requireOnPoint(id, ctx, a -> a.hasPermission("relay-point", "pricing"))
                .flatMap(rp -> pricing.upsertPolicy(rp.getId(), toPolicy(body)))
                .map(p -> ResponseEntity.ok(toDto(p)))
                .onErrorResume(IllegalArgumentException.class, e -> Mono.just(ResponseEntity.notFound().build()));
    }

    private static RelayPointPricingPolicy toPolicy(RelayPointPricingDTO d) {
        return RelayPointPricingPolicy.builder()
                .pricePerKg(d.getPricePerKg()).pricePerCbm(d.getPricePerCbm()).pricePerDay(d.getPricePerDay())
                .gracePeriodDays(d.getGracePeriodDays()).penaltyPerDay(d.getPenaltyPerDay())
                .fragileSurcharge(d.getFragileSurcharge()).perishableSurcharge(d.getPerishableSurcharge())
                .baseFee(d.getBaseFee()).currency(d.getCurrency()).build();
    }

    private static RelayPointPricingDTO toDto(RelayPointPricingPolicy p) {
        return RelayPointPricingDTO.builder()
                .pricePerKg(p.getPricePerKg()).pricePerCbm(p.getPricePerCbm()).pricePerDay(p.getPricePerDay())
                .gracePeriodDays(p.getGracePeriodDays()).penaltyPerDay(p.getPenaltyPerDay())
                .fragileSurcharge(p.getFragileSurcharge()).perishableSurcharge(p.getPerishableSurcharge())
                .baseFee(p.getBaseFee()).currency(p.getCurrency()).build();
    }
}
