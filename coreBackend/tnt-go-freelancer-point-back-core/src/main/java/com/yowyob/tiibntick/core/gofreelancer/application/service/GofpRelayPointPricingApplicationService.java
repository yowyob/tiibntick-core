package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.GofpRelayPointPricingDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.GofpRelayPointPricingUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointPricingRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPointPricing;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Storage/handling pricing policy for a Point Relais. See
 * {@link GofpRelayPointPricing}'s javadoc for why this is a new table rather
 * than the pre-existing {@code RelayPointPricingPolicy}.
 *
 * @author MANFOUO BRAUN
 */
@Service
@RequiredArgsConstructor
public class GofpRelayPointPricingApplicationService implements GofpRelayPointPricingUseCase {

    private final GofpRelayPointPricingRepository repository;

    @Override
    public Mono<GofpRelayPointPricingDTO> getPricing(UUID relayPointId) {
        return repository.findByRelayPointId(relayPointId).map(GofpRelayPointPricingApplicationService::toDto);
    }

    @Override
    public Mono<GofpRelayPointPricingDTO> upsertPricing(UUID relayPointId, GofpRelayPointPricingDTO request) {
        return repository.findByRelayPointId(relayPointId)
                .defaultIfEmpty(GofpRelayPointPricing.builder().relayPointId(relayPointId).build())
                .flatMap(existing -> {
                    Instant now = Instant.now();
                    existing.setPricePerKg(request.getPricePerKg());
                    existing.setPricePerCbm(request.getPricePerCbm());
                    existing.setPricePerDay(request.getPricePerDay());
                    existing.setGracePeriodDays(request.getGracePeriodDays());
                    existing.setPenaltyPerDay(request.getPenaltyPerDay());
                    existing.setFragileSurcharge(request.getFragileSurcharge());
                    existing.setPerishableSurcharge(request.getPerishableSurcharge());
                    existing.setBaseFee(request.getBaseFee());
                    existing.setCurrency(request.getCurrency());
                    existing.setUpdatedAt(now);
                    if (existing.getCreatedAt() == null) {
                        existing.setCreatedAt(now);
                    }
                    return repository.save(existing);
                })
                .map(GofpRelayPointPricingApplicationService::toDto);
    }

    private static GofpRelayPointPricingDTO toDto(GofpRelayPointPricing p) {
        return GofpRelayPointPricingDTO.builder()
                .pricePerKg(p.getPricePerKg())
                .pricePerCbm(p.getPricePerCbm())
                .pricePerDay(p.getPricePerDay())
                .gracePeriodDays(p.getGracePeriodDays())
                .penaltyPerDay(p.getPenaltyPerDay())
                .fragileSurcharge(p.getFragileSurcharge())
                .perishableSurcharge(p.getPerishableSurcharge())
                .baseFee(p.getBaseFee())
                .currency(p.getCurrency())
                .build();
    }
}
