package com.yowyob.tiibntick.core.linkback.adapter.in.web.request;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** The Link front publishes announcements with this exact JSON: it must read back into the request. */
class PublishBoardEntryRequestJsonTest {

    private static final String BODY = """
            {
              "title": "Colis fragile",
              "description": "A remettre en main propre",
              "offeredAmount": 2500,
              "currency": "XAF",
              "packageSpec": {"weightKg": 2.5, "widthCm": 30, "heightCm": 20, "lengthCm": 40, "fragile": true, "perishable": false},
              "pickupAddress": {"landmark": "Marché Mokolo", "city": "Yaoundé", "country": "CM", "coordinates": {"latitude": 3.87, "longitude": 11.5}},
              "deliveryAddress": {"landmark": "Carrefour Bastos", "city": "Yaoundé", "country": "CM", "coordinates": {"latitude": 3.89, "longitude": 11.51}},
              "recipient": {"name": "Awa", "phoneNumber": "+237600000000"},
              "urgency": "EXPRESS"
            }
            """;

    @Test
    @DisplayName("the JSON sent by the Link front deserializes into the publish request")
    void frontBodyReadsBack() throws Exception {
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
        PublishBoardEntryRequest r = mapper.readValue(BODY, PublishBoardEntryRequest.class);

        assertThat(r.title()).isEqualTo("Colis fragile");
        assertThat(r.packageSpec().weightKg()).isEqualTo(2.5);
        assertThat(r.pickupAddress().coordinates().latitude()).isEqualTo(3.87);
        assertThat(r.deliveryAddress().coordinates().longitude()).isEqualTo(11.51);
        assertThat(r.recipient().phoneNumber()).isEqualTo("+237600000000");
    }
}
