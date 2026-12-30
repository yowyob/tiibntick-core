package com.yowyob.tiibntick.delivery.domain.statemachine;

import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Delivery;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Parcel;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryKind;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryUrgency;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.DeliveryAddress;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.PackageSpecification;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.ParcelCustody;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.GeoCoordinates;
import com.yowyob.tiibntick.core.delivery.domain.exception.InvalidDeliveryStateTransitionException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Pooling: a parcel waiting at a relay hub is taken on by another courier, and the two legs are published. */
class DeliveryRelayHandoverTest {

    private static final GeoCoordinates PICKUP = new GeoCoordinates(3.8840, 11.5130);
    private static final GeoCoordinates DESTINATION = new GeoCoordinates(3.8160, 11.5200);
    private static final GeoCoordinates HUB = new GeoCoordinates(3.8667, 11.5167);

    private static final UUID HUB_ID = UUID.randomUUID();

    private static Delivery atRelay(UUID courier) {
        return build(courier, DeliveryStatus.AT_RELAY_HUB);
    }

    private static Delivery build(UUID courier, DeliveryStatus state) {
        UUID deliveryId = UUID.randomUUID();
        boolean relay = state == DeliveryStatus.AT_RELAY_HUB;
        Parcel parcel = Parcel.builder()
                .id(UUID.randomUUID())
                .trackingCode("TNT-20261127-ABCDEFGH")
                .specification(new PackageSpecification(2.0, 10, 10, 10, false, false, "Box"))
                .status(DeliveryParcelCorrespondenceTest.consistentParcel(DeliveryKind.OUTBOUND, state, true).iterator().next())
                .currentDeliveryId(deliveryId)
                .deliveryIds(new ArrayList<>(List.of(deliveryId)))
                .custody(relay ? ParcelCustody.relay(HUB_ID, null) : ParcelCustody.courier(courier))
                .createdAt(Instant.now())
                .version(1L)
                .build();
        return Delivery.builder()
                .id(deliveryId)
                .tenantId(UUID.randomUUID())
                .senderId(UUID.randomUUID())
                .parcel(parcel)
                .pickupAddress(new DeliveryAddress("Rue 1", "Carrefour", "Bastos", "Yaounde", "CM", PICKUP))
                .deliveryAddress(new DeliveryAddress("Rue 2", "Marché", "Mvan", "Yaounde", "CM", DESTINATION))
                .urgency(DeliveryUrgency.STANDARD)
                .status(state)
                .deliveryPersonId(courier)
                .relayHubId(relay ? HUB_ID : null)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .version(4L)
                .build();
    }

    @Test
    @DisplayName("the new courier gets the delivery in transit, with the legs: pickup to hub for the first, hub to destination for the second")
    void legsAreTheProrata() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        Delivery d = atRelay(first);

        d.handOverFromRelayHub(null, second, HUB);

        assertThat(d.getStatus()).isEqualTo(DeliveryStatus.IN_TRANSIT);
        assertThat(d.getDeliveryPersonId()).isEqualTo(second);
        assertThat(d.getRelayHubId()).isNull();
        Map<String, Object> details = d.getAggregateEvents().getLast().details();
        assertThat(details).containsEntry("replacedCourierId", first.toString())
                .containsEntry("replacementCourierId", second.toString());
        assertThat((BigDecimal) details.get("replacedLegKm")).isEqualByComparingTo(km(PICKUP.haversineDistanceTo(HUB)));
        assertThat((BigDecimal) details.get("remainingKm")).isEqualByComparingTo(km(HUB.haversineDistanceTo(DESTINATION)));
        assertThat(d.getLegStartLatitude()).isEqualTo(HUB.latitude());
    }

    @Test
    @DisplayName("the same courier taking it back publishes no legs")
    void sameCourierHasNoLegs() {
        UUID first = UUID.randomUUID();
        Delivery d = atRelay(first);
        d.handOverFromRelayHub(null, first, HUB);
        assertThat(d.getAggregateEvents().getLast().details()).doesNotContainKey("replacementCourierId");
    }

    @Test
    @DisplayName("a parcel that is not waiting at a relay hub cannot be handed over")
    void onlyAtRelay() {
        Delivery inTransit = build(UUID.randomUUID(), DeliveryStatus.IN_TRANSIT);
        assertThatThrownBy(() -> inTransit.handOverFromRelayHub(null, UUID.randomUUID(), HUB))
                .isInstanceOf(InvalidDeliveryStateTransitionException.class);
    }

    private static BigDecimal km(double v) {
        return BigDecimal.valueOf(v).setScale(3, java.math.RoundingMode.HALF_UP);
    }
}
