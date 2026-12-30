package com.yowyob.tiibntick.core.media.adapter.in.rest;

import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.media.domain.MediaFile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Audit 2026-12-25, F1 (LOG-003): a signed link is only given for a file of one's own tenant, to its owner or to staff. */
@DisplayName("F1 — médias : lien signé réservé au propriétaire, au même tenant, ou au personnel autorisé")
class MediaReadAccessTest {

    private final UUID tenant = UUID.randomUUID();
    private final UUID owner = UUID.randomUUID();
    private final MediaFile file = MediaFile.builder().tenantId(tenant.toString()).ownerUserId(owner.toString()).build();

    private TntUserIdentity who(UUID user, UUID tenantId, String... permissions) {
        return new TntUserIdentity(user, tenantId, null, null, null, Set.of(permissions), false);
    }

    @Test
    void ownerOfTheSameTenantReads() {
        assertThat(MediaRestController.mayRead(file, who(owner, tenant))).isTrue();
    }

    @Test
    void anotherAccountOfTheSameTenantDoesNot() {
        assertThat(MediaRestController.mayRead(file, who(UUID.randomUUID(), tenant))).isFalse();
    }

    @Test
    void staffOfTheSameTenantReads() {
        assertThat(MediaRestController.mayRead(file, who(UUID.randomUUID(), tenant, "actor:approve"))).isTrue();
    }

    @Test
    void nobodyReadsAcrossTenantsNotEvenTheNamedOwnerOrStaff() {
        UUID elsewhere = UUID.randomUUID();
        assertThat(MediaRestController.mayRead(file, who(owner, elsewhere))).isFalse();
        assertThat(MediaRestController.mayRead(file, who(UUID.randomUUID(), elsewhere, "actor:approve"))).isFalse();
    }

    @Test
    void anonymousReadsNothing() {
        assertThat(MediaRestController.mayRead(file, null)).isFalse();
        assertThat(MediaRestController.mayRead(file, who(null, tenant))).isFalse();
    }

    @Test
    void theValidityOfALinkIsCapped() {
        assertThat(MediaRestController.MAX_DOWNLOAD_TTL_SECONDS).isLessThanOrEqualTo(900);
    }
}
