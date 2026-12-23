package com.yowyob.tiibntick.core.gofreelancer.adapter.out.geo;

import com.yowyob.tiibntick.core.geo.application.port.in.IGeocodeUseCase;
import com.yowyob.tiibntick.core.geo.domain.model.AddressResult;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** D-237: an address that cannot be located gives nothing, no longer the centre of Yaoundé. */
@DisplayName("GeoCoreAdapter — coordinates of an address, or nothing")
class GeoCoreAdapterTest {

    @Test
    @DisplayName("a located address gives its coordinates")
    void located() {
        IGeocodeUseCase geo = mock(IGeocodeUseCase.class);
        when(geo.geocode("Bastos, Yaoundé", null))
                .thenReturn(Mono.just(AddressResult.of("Bastos", GeoPoint.of(3.89, 11.51), "Bastos", "YDE", 0.8)));
        assertThat(new GeoCoreAdapter(geo).getCoordinatesFromAddress("Bastos, Yaoundé").block()).containsExactly(3.89, 11.51);
    }

    @Test
    @DisplayName("a geocoding failure gives no coordinates at all (no made-up position)")
    void failureIsEmpty() {
        IGeocodeUseCase geo = mock(IGeocodeUseCase.class);
        when(geo.geocode("nowhere", null)).thenReturn(Mono.error(new IllegalStateException("MAAS down")));
        assertThat(new GeoCoreAdapter(geo).getCoordinatesFromAddress("nowhere").block()).isNull();
    }
}
