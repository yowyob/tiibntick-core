package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.application.port.in.RelayPointPricingUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.RelayPointPricingRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayPointPricingPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Reads and writes the tariff the price calculator uses for a relay point (see {@link RelayPointPricingUseCase}). */
@Service
@RequiredArgsConstructor
public class RelayPointPricingApplicationService implements RelayPointPricingUseCase {

    static final String DEFAULT_CURRENCY = "FCFA";

    private final RelayPointPricingRepository repository;

    @Override
    public Mono<RelayPointPricingPolicy> getPolicy(UUID relayPointId) {
        return repository.findByLogisticsId(relayPointId);
    }

    @Override
    public Mono<RelayPointPricingPolicy> upsertPolicy(UUID relayPointId, RelayPointPricingPolicy changes) {
        return repository.findByLogisticsId(relayPointId)
                .defaultIfEmpty(RelayPointPricingPolicy.builder().logisticsId(relayPointId)
                        .pricePerKg(0.0).pricePerCbm(0.0).pricePerDay(0.0).gracePeriodDays(0).penaltyPerDay(0.0)
                        .fragileSurcharge(0.0).perishableSurcharge(0.0).baseFee(0.0).currency(DEFAULT_CURRENCY)
                        .build())
                .map(current -> merge(current, changes))
                .flatMap(repository::save);
    }

    private static RelayPointPricingPolicy merge(RelayPointPricingPolicy current, RelayPointPricingPolicy in) {
        if (in.getPricePerKg() != null) current.setPricePerKg(in.getPricePerKg());
        if (in.getPricePerCbm() != null) current.setPricePerCbm(in.getPricePerCbm());
        if (in.getPricePerDay() != null) current.setPricePerDay(in.getPricePerDay());
        if (in.getGracePeriodDays() != null) current.setGracePeriodDays(in.getGracePeriodDays());
        if (in.getPenaltyPerDay() != null) current.setPenaltyPerDay(in.getPenaltyPerDay());
        if (in.getFragileSurcharge() != null) current.setFragileSurcharge(in.getFragileSurcharge());
        if (in.getPerishableSurcharge() != null) current.setPerishableSurcharge(in.getPerishableSurcharge());
        if (in.getBaseFee() != null) current.setBaseFee(in.getBaseFee());
        if (in.getCurrency() != null && !in.getCurrency().isBlank()) current.setCurrency(in.getCurrency().strip());
        return current;
    }
}
