package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.jackson;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;

import java.io.IOException;
import java.util.Arrays;

/**
 * D-192 — reads a delivery status sent to the REST API through {@link DeliveryStatus#fromValue}, so that
 * {@code AT_RELAY_POINT} (the name before lot evt-l2, still sent by a BFF deployed before the core) is read as
 * {@link DeliveryStatus#AT_RELAY_HUB}. Lives in the web layer: the domain enum keeps no framework annotation.
 * Only reads — the core never writes {@code AT_RELAY_POINT}. An unknown value stays a 400 with an explicit message.
 */
public class DeliveryStatusInputDeserializer extends JsonDeserializer<DeliveryStatus> {

    @Override
    public DeliveryStatus deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        String raw = parser.getValueAsString();
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return DeliveryStatus.fromValue(raw.trim());
        } catch (IllegalArgumentException e) {
            return (DeliveryStatus) context.handleWeirdStringValue(DeliveryStatus.class, raw,
                    "not one of " + Arrays.toString(DeliveryStatus.values())
                            + " (AT_RELAY_POINT is accepted as AT_RELAY_HUB)");
        }
    }
}
