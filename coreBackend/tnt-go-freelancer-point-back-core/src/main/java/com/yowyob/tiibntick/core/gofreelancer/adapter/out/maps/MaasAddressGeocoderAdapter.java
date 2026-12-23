package com.yowyob.tiibntick.core.gofreelancer.adapter.out.maps;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IAddressGeocoderPort;
import com.yowyob.tiibntick.core.gofreelancer.application.service.MapsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** Géocodage des adresses par Yowyob Location &amp; Maps, avec le jeton de la personne servie (cache de {@link MapsService}). */
@Component
@RequiredArgsConstructor
public class MaasAddressGeocoderAdapter implements IAddressGeocoderPort {

    private final MapsService maps;

    @Override
    public Mono<double[]> geocode(String address) {
        return maps.geocode(address).next().map(m -> new double[] {m.lat(), m.lon()});
    }
}
