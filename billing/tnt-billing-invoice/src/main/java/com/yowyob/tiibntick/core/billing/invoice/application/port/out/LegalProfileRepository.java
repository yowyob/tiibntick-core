package com.yowyob.tiibntick.core.billing.invoice.application.port.out;

import com.yowyob.tiibntick.core.billing.invoice.domain.model.LegalProfile;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Outbound port: the legal profile of each country (D-381). */
public interface LegalProfileRepository {

    Mono<LegalProfile> findByCountry(String countryCode);

    Flux<LegalProfile> findAll();

    /** Inserts or replaces the profile of the country; {@code updatedBy} is the administrator who changed it. */
    Mono<LegalProfile> save(LegalProfile profile, UUID updatedBy);
}
