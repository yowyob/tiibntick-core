package com.yowyob.tiibntick.core.inventory.adapter.in.web;

import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Audit 2026-12-25, SEC-008: who counts as the staff of a hub (couriers and clients do not). */
@DisplayName("SEC-008 — personnel de hub")
class InventoryHubStaffTest {

    private TntUserIdentity who(String... permissions) {
        return new TntUserIdentity(UUID.randomUUID(), UUID.randomUUID(), null, null, null, Set.of(permissions), false);
    }

    @Test
    void hubStaffIsRecognisedByAHubPermission() {
        assertThat(InventoryController.isHubStaff(who("hub:manage"))).isTrue();
        assertThat(InventoryController.isHubStaff(who("hub:occupancy"))).isTrue();
        assertThat(InventoryController.isHubStaff(who("hub:read"))).isTrue();
    }

    @Test
    void aCourierWhoOnlySearchesHubsOrAClientIsNotStaff() {
        assertThat(InventoryController.isHubStaff(who("hub:search", "delivery:relay-handoff"))).isFalse();
        assertThat(InventoryController.isHubStaff(who())).isFalse();
        assertThat(InventoryController.isHubStaff(null)).isFalse();
    }
}
