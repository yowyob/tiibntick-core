package com.yowyob.tiibntick.core.delivery.adapter.in.web.response;

import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Parcel;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.PackageSpecification;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PublicTrackingResponseParcelOnlyTest {

    @Test
    void aParcelWithoutDeliveryShowsItsStateAndNoLeg() {
        Parcel parcel = Parcel.create(new PackageSpecification(1.0, 10.0, 10.0, 10.0, false, false, "colis"));

        PublicTrackingResponse r = PublicTrackingResponse.ofParcelOnly("TNT-20261214-ABCDEFGH", parcel);

        assertThat(r.trackingCode()).isEqualTo("TNT-20261214-ABCDEFGH");
        assertThat(r.parcelStatus()).isEqualTo("CREATED");
        assertThat(r.history()).isEmpty();
        assertThat(r.registeredAt()).isNotNull();
        assertThat(r.updatedAt()).isNotNull();
    }
}
