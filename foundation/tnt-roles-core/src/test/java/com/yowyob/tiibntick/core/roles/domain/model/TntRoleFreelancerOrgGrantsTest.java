package com.yowyob.tiibntick.core.roles.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Who may act on the freelancer micro-organisations and on KYC. The owner permission only says that a
 * freelancer may act as an owner; the Core checks that the caller owns the organisation named by the request
 * (FreelancerOrgAccessPolicy in tnt-organization-core).
 */
@DisplayName("TntRole — freelancer organisation, KYC and moderation grants")
class TntRoleFreelancerOrgGrantsTest {

    @Test
    @DisplayName("a freelancer manages its own organisation and may join one, but cannot moderate")
    void freelancerIsOwnerNotModerator() {
        assertThat(TntRole.FREELANCER.defaultPermissions())
                .contains(TntPermission.FREELANCER_ORG_OWNER, TntPermission.FREELANCER_ORG_JOIN,
                        TntPermission.FREELANCER_ORG_READ)
                .doesNotContain(TntPermission.FREELANCER_ORG_MODERATE, TntPermission.KYC_VALIDATE,
                        TntPermission.FREELANCER_ORG_ADMIN_READ);
    }

    @Test
    @DisplayName("the support agent validates KYC and moderates the organisations")
    void supportAgentModerates() {
        assertThat(TntRole.SUPPORT_AGENT.defaultPermissions())
                .contains(TntPermission.KYC_VALIDATE, TntPermission.FREELANCER_ORG_MODERATE,
                        TntPermission.FREELANCER_ORG_READ);
    }

    @Test
    @DisplayName("no other role than the support agent and the administrator validates KYC or moderates")
    void onlySupportAndAdminModerate() {
        for (TntRole role : TntRole.values()) {
            if (role == TntRole.SUPPORT_AGENT || role == TntRole.TNT_ADMIN) {
                continue;
            }
            assertThat(role.defaultPermissions())
                    .as("%s", role)
                    .doesNotContain(TntPermission.KYC_VALIDATE, TntPermission.FREELANCER_ORG_MODERATE);
        }
    }

    @Test
    @DisplayName("a POINT relay operator does not read the relay points of agencies, but keeps the shared hub network")
    void relayOperatorDoesNotReadAgencyHubs() {
        // hub:read guards only the agency relay points (HubRelaisController); hub:search and hub:occupancy also guard
        // the platform hub network of tnt-geo-core, which a POINT relay operator uses (D-222).
        assertThat(TntRole.RELAY_OPERATOR.defaultPermissions())
                .doesNotContain(TntPermission.HUB_READ)
                .contains(TntPermission.HUB_SEARCH, TntPermission.HUB_OCCUPANCY);
        assertThat(TntRole.AGENCY_HUB_OPERATOR.defaultPermissions()).contains(TntPermission.HUB_READ);
    }
}
