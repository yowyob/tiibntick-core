package com.yowyob.tiibntick.core.gofreelancer.application.port.in;

import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AddressDTO;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Inbound port for address management use cases.
 */
public interface AddressUseCase {

    Mono<AddressDTO> createAddress(AddressDTO dto);

    Mono<AddressDTO> getAddressById(UUID id);

    Flux<AddressDTO> getAllAddresses();

    Mono<AddressDTO> updateAddress(UUID id, AddressDTO dto);

    Mono<Void> deleteAddress(UUID id);

    Flux<AddressDTO> searchAddresses(String query);

    /** Same search, narrowed to a city (the form already knows it): geocoding is biased to it and the fallback address carries it. */
    default Flux<AddressDTO> searchAddresses(String query, String city) {
        return searchAddresses(query);
    }

    /**
     * Same search, narrowed to a city and a country (ISO 3166-1 alpha-2, e.g. {@code CM}, {@code CI}): the fallback
     * address carries them instead of the platform default (D-226).
     */
    default Flux<AddressDTO> searchAddresses(String query, String city, String country) {
        return searchAddresses(query, city);
    }
}
