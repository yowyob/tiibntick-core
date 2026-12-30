package com.yowyob.tiibntick.core.sync.domain.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Who may read a journal row (D-362, audit LOG-018). */
class SyncScopeKeysTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private final UUID sender = UUID.randomUUID();
    private final UUID courier = UUID.randomUUID();
    private final UUID agency = UUID.randomUUID();
    private final UUID org = UUID.randomUUID();

    private List<String> keys(String type, String json, String writer) throws Exception {
        return SyncScopeKeys.keysFor(type, JSON.readTree(json), writer);
    }

    @Test
    @DisplayName("a delivery is readable by its sender, its courier, its agency and its organization")
    void deliveryKeys() throws Exception {
        String envelope = "{\"aggregateType\":\"DELIVERY\",\"actor\":{\"type\":\"COURIER\",\"id\":\"" + courier + "\"},"
                + "\"payload\":{\"senderId\":\"" + sender + "\",\"courierId\":\"" + courier + "\",\"agencyId\":\""
                + agency + "\",\"freelancerOrgId\":\"" + org + "\",\"pickupAddress\":{\"city\":\"Douala\"}}}";
        assertThat(keys("DELIVERY", envelope, null)).containsExactlyInAnyOrder(
                "u:" + sender, "u:" + courier, "a:" + agency, "o:" + org);
    }

    @Test
    @DisplayName("a dispute opens to its parties and to the STAFF of its agency, not to the members")
    void disputeKeys() throws Exception {
        UUID respondent = UUID.randomUUID();
        String envelope = "{\"payload\":{\"claimantId\":\"" + sender + "\",\"respondentId\":\"" + respondent
                + "\",\"mediatorId\":null,\"agencyId\":\"" + agency + "\"},\"actor\":{\"type\":\"SYSTEM\",\"id\":null}}";
        List<String> keys = keys("DISPUTE", envelope, null);
        assertThat(keys).containsExactlyInAnyOrder("u:" + sender, "u:" + respondent, "s:DISPUTE:a:" + agency);
        assertThat(keys).doesNotContain("a:" + agency);
    }

    @Test
    @DisplayName("an incident opens to its reporter and to the staff of its agency")
    void incidentKeys() throws Exception {
        String envelope = "{\"payload\":{\"reportedByActorId\":\"" + courier + "\",\"agencyId\":\"" + agency
                + "\",\"deliveryId\":\"" + UUID.randomUUID() + "\"}}";
        assertThat(keys("INCIDENT", envelope, null))
                .containsExactlyInAnyOrder("u:" + courier, "s:INCIDENT:a:" + agency);
    }

    @Test
    @DisplayName("a parcel opens to the holder of its custody and to the actor of the change, nothing else")
    void parcelKeys() throws Exception {
        String envelope = "{\"actor\":{\"type\":\"SENDER\",\"id\":\"" + sender + "\"},\"payload\":{\"custody\":"
                + "{\"holderType\":\"COURIER\",\"holderId\":\"" + courier + "\"},\"trackingCode\":\"TNT-1\"}}";
        assertThat(keys("PARCEL", envelope, null)).containsExactlyInAnyOrder("u:" + sender, "u:" + courier);
        assertThat(SyncScopeKeys.accumulates("PARCEL")).isTrue();
        assertThat(SyncScopeKeys.accumulates("DELIVERY")).isFalse();
    }

    @Test
    @DisplayName("announcements are gated on the permission to answer them; relay points and listings are public")
    void gatedAndPublic() throws Exception {
        assertThat(keys("ANNOUNCEMENT", "{\"payload\":{\"creatorId\":\"" + sender + "\"}}", null))
                .containsExactlyInAnyOrder("u:" + sender, "perm:announcement:respond");
        assertThat(keys("RELAY_HUB", "{\"hubId\":\"" + UUID.randomUUID() + "\"}", null)).contains(SyncScopeKeys.PUBLIC);
        assertThat(keys("MARKET_LISTING", "{\"providerId\":\"" + courier + "\"}", null))
                .contains(SyncScopeKeys.PUBLIC, "u:" + courier);
    }

    @Test
    @DisplayName("a type with no party gives no key: only staff read it; free text and technical ids are never keys")
    void nothingKnown() throws Exception {
        assertThat(keys("GEOFENCE_TRIGGER", "{\"zone\":\"A\",\"userId\":\"not-a-uuid\"}", null)).isEmpty();
    }

    @Test
    @DisplayName("a pushed payload that is not JSON still gives the writer's key")
    void writerOfAPayloadThatIsNotJson() {
        assertThat(SyncScopeKeys.keysForPayload("MISSION", "not json at all", courier.toString()))
                .containsExactly("u:" + courier);
        assertThat(SyncScopeKeys.keysForPayload("MISSION", null, "system")).isEmpty();
    }
}
