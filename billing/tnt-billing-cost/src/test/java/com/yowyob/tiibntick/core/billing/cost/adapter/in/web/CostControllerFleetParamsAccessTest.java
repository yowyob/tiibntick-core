package com.yowyob.tiibntick.core.billing.cost.adapter.in.web;

import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Audit 2026-12-25, SEC-010: the cost parameters of an organisation are its own. */
@DisplayName("SEC-010 — paramètres de coût de flotte")
class CostControllerFleetParamsAccessTest {

    private final UUID org = UUID.randomUUID();
    private final UUID agency = UUID.randomUUID();

    private TntUserIdentity who(UUID organization, UUID ag, String... permissions) {
        return new TntUserIdentity(UUID.randomUUID(), UUID.randomUUID(), null, organization, ag, Set.of(permissions), false);
    }

    @Test
    void membersOfTheOrganisationOrItsAgencyActForIt() {
        assertThat(CostController.mayActFor(who(org, null), org.toString())).isTrue();
        assertThat(CostController.mayActFor(who(null, agency), agency.toString())).isTrue();
    }

    @Test
    void aStrangerWhoWritesAnotherOrganisationsIdIsRefused() {
        assertThat(CostController.mayActFor(who(org, agency), UUID.randomUUID().toString())).isFalse();
        assertThat(CostController.mayActFor(who(null, null), org.toString())).isFalse();
        assertThat(CostController.mayActFor(null, org.toString())).isFalse();
        assertThat(CostController.mayActFor(who(org, null), null)).isFalse();
    }

    @Test
    void platformStaffActForAnyOrganisation() {
        assertThat(CostController.mayActFor(who(null, null, "delivery-admin:manage"), org.toString())).isTrue();
    }
}
