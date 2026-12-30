package com.yowyob.tiibntick.core.auth.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("TntUserIdentity — organization and agency scope (SEC-016)")
class TntUserIdentityScopeTest {

    private static final UUID ORG = UUID.randomUUID();
    private static final UUID AGENCY = UUID.randomUUID();

    private static TntUserIdentity who(UUID org, UUID agency, String... permissions) {
        return new TntUserIdentity(UUID.randomUUID(), UUID.randomUUID(), null, org, agency, Set.of(permissions), false);
    }

    @Test
    void anOrganizationOtherThanTheTokensIsRefusedUnlessPlatformAdmin() {
        assertThat(who(ORG, null).mayActOnOrganization(ORG)).isTrue();
        assertThat(who(ORG, null).mayActOnOrganization(UUID.randomUUID())).isFalse();
        assertThat(who(null, null, "accounting:read").mayActOnOrganization(ORG)).isFalse();
        assertThat(who(ORG, null).mayActOnOrganization(null)).isFalse();
        assertThat(who(ORG, null, "tnt:platform:admin").mayActOnOrganization(UUID.randomUUID())).isTrue();
        assertThat(who(ORG, null, "ROLE_TNT_ADMIN").mayActOnOrganization(UUID.randomUUID())).isTrue();
    }

    @Test
    void anAgencyBoundCallerActsOnItsAgencyOnly() {
        assertThat(who(ORG, AGENCY).mayActOnAgency(AGENCY)).isTrue();
        assertThat(who(ORG, AGENCY).mayActOnAgency(UUID.randomUUID())).isFalse();
        assertThat(who(ORG, null).mayActOnAgency(UUID.randomUUID())).isTrue(); // organization-level caller
        assertThat(who(ORG, AGENCY).mayActOnAgency(null)).isFalse();
    }
}
