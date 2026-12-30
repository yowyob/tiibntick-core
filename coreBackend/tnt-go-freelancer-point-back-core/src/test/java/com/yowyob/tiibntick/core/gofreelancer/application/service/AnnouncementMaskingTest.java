package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.common.vo.Address;
import com.yowyob.tiibntick.common.vo.GeoCoordinates;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AddressDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AnnouncementResponseDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Audit 2026-12-25, F1 (GOFPM-004): a courier who is not (yet) chosen sees the announcement without personal data. */
@DisplayName("F1 — annonce vue par un candidat : sans données personnelles")
class AnnouncementMaskingTest {

    @Test
    void phonesEmailsSignatureCodesAndExactAddressAreRemoved() {
        UUID addressId = UUID.randomUUID();
        AnnouncementResponseDTO d = new AnnouncementResponseDTO();
        d.setRecipientPhone("+237690000001");
        d.setRecipientEmail("r@example.org");
        d.setRecipientLastName("Mballa");
        d.setShipperPhone("+237690000002");
        d.setShipperEmail("s@example.org");
        d.setShipperLastName("Fotso");
        d.setSignatureUrl("signature.png");
        d.setConfirmationCode("123456");
        d.setDeliveryConfirmationCode("654321");
        d.setPickupAddress(AddressDTO.builder().id(addressId).address(Address.builder()
                .street("Rue 1.234").quarter("Bastos").city("Yaounde").country("CM")
                .coordinates(GeoCoordinates.of(3.866712, 11.516355)).build()).build());

        AnnouncementResponseDTO masked = AnnouncementViews.maskedForCandidates(d);

        assertThat(masked.getRecipientPhone()).isNull();
        assertThat(masked.getRecipientEmail()).isNull();
        assertThat(masked.getShipperPhone()).isNull();
        assertThat(masked.getShipperEmail()).isNull();
        assertThat(masked.getSignatureUrl()).isNull();
        assertThat(masked.getConfirmationCode()).isNull();
        assertThat(masked.getDeliveryConfirmationCode()).isNull();
        assertThat(masked.getRecipientLastName()).isEqualTo("M.");
        assertThat(masked.getShipperLastName()).isEqualTo("F.");

        AddressDTO a = masked.getPickupAddress();
        assertThat(a.getId()).as("the exact address cannot be fetched by id").isNull();
        assertThat(a.getAddress().getStreet()).as("the real street is gone").isEmpty();
        assertThat(a.getAddress().getQuarter()).contains("Bastos");
        assertThat(a.getAddress().getCity()).isEqualTo("Yaounde");
        assertThat(a.getAddress().getCoordinates().orElseThrow().getLatitude()).isEqualTo(3.87);
        assertThat(a.getAddress().getCoordinates().orElseThrow().getLongitude()).isEqualTo(11.52);
    }

    @Test
    void nullStaysNull() {
        assertThat(AnnouncementViews.maskedForCandidates(null)).isNull();
    }
}
