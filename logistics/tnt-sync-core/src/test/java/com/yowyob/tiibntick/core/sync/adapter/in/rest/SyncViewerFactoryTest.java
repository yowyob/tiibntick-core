package com.yowyob.tiibntick.core.sync.adapter.in.rest;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.sync.domain.model.SyncViewer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** What a caller may pull, from the token alone (D-362, audit LOG-018). */
class SyncViewerFactoryTest {

    private final UUID user = UUID.randomUUID();
    private final UUID org = UUID.randomUUID();
    private final UUID agency = UUID.randomUUID();

    private TntSecurityContext ctx(UUID organization, UUID agencyId, Set<String> roles, Set<String> permissions) {
        return new TntSecurityContext(user, UUID.randomUUID(), null, organization, agencyId, null, roles, permissions,
                true, false, null);
    }

    @Test
    @DisplayName("a courier holds its own key, its agency's and the public one, and no staff key")
    void courier() {
        SyncViewer viewer = SyncViewerFactory.from(ctx(org, agency, Set.of("PERMANENT_DELIVERER"),
                Set.of("mission:start", "incident:create", "announcement:respond")));
        assertThat(viewer.keys()).contains("u:" + user, "o:" + org, "a:" + agency, "*", "perm:announcement:respond");
        assertThat(viewer.keys()).noneMatch(k -> k.startsWith("s:"));
        assertThat(viewer.tenantWideTypes()).isEmpty();
        assertThat(viewer.unrestricted()).isFalse();
    }

    @Test
    @DisplayName("an agency manager is staff for disputes and incidents of its own organization and agency only")
    void agencyManager() {
        SyncViewer viewer = SyncViewerFactory.from(ctx(org, agency, Set.of("AGENCY_MANAGER"),
                Set.of("dispute:resolve", "incident:manage")));
        assertThat(viewer.keys()).contains("s:DISPUTE:o:" + org, "s:DISPUTE:a:" + agency,
                "s:INCIDENT:o:" + org, "s:INCIDENT:a:" + agency);
        assertThat(viewer.tenantWideTypes()).isEmpty();
    }

    @Test
    @DisplayName("a mediator with no organization reads every dispute and incident of the tenant, not the deliveries")
    void mediator() {
        SyncViewer viewer = SyncViewerFactory.from(ctx(null, null, Set.of("MEDIATOR"),
                Set.of("dispute:resolve", "incident:manage")));
        assertThat(viewer.tenantWideTypes()).containsExactlyInAnyOrder("DISPUTE", "INCIDENT");
    }

    @Test
    @DisplayName("a support agent also reads the deliveries and parcels of the tenant")
    void supportAgent() {
        SyncViewer viewer = SyncViewerFactory.from(ctx(null, null, Set.of("SUPPORT_AGENT"),
                Set.of("dispute:resolve", "incident:manage")));
        assertThat(viewer.tenantWideTypes()).contains("DISPUTE", "INCIDENT", "DELIVERY", "PARCEL");
    }

    @Test
    @DisplayName("a client that merely holds dispute:read is not staff")
    void clientIsNoStaff() {
        SyncViewer viewer = SyncViewerFactory.from(ctx(null, null, Set.of("CLIENT"),
                Set.of("dispute:create", "dispute:read")));
        assertThat(viewer.tenantWideTypes()).isEmpty();
        assertThat(viewer.keys()).noneMatch(k -> k.startsWith("s:"));
    }

    @Test
    @DisplayName("the platform administrator reads everything; a context without a person reads the public rows only")
    void adminAndAnonymous() {
        assertThat(SyncViewerFactory.from(ctx(null, null, Set.of("TNT_ADMIN"), Set.of())).unrestricted()).isTrue();
        assertThat(SyncViewerFactory.from(ctx(null, null, Set.of(), Set.of("tnt:platform:admin"))).unrestricted())
                .isTrue();
        assertThat(SyncViewerFactory.from(ctx(null, null, Set.of("FREELANCER"), Set.of("dispute:*"))).unrestricted())
                .isFalse();
        SyncViewer nobody = SyncViewerFactory.from(null);
        assertThat(nobody.keys()).containsExactly("*");
        assertThat(nobody.unrestricted()).isFalse();
    }
}
