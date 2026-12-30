package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import com.yowyob.tiibntick.core.actor.domain.model.ActorIdentitySummary;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Audit 2026-12-25, LMA-006: a display name is public, phone and e-mail belong to the person. */
@DisplayName("LMA-006 — identité d'un acteur")
class ActorIdentityMaskingTest {

    private final UUID actor = UUID.randomUUID();
    private final ActorIdentitySummary summary = new ActorIdentitySummary(actor, "Awa M.", "+237690000001", "awa@example.org");

    private TntUserIdentity who(UUID user) {
        return new TntUserIdentity(user, UUID.randomUUID(), null, null, null, Set.of(), false);
    }

    @Test
    void anotherAccountSeesTheNameOnly() {
        var r = ActorIdentityController.toResponse(summary, who(UUID.randomUUID()));
        assertThat(r.displayName()).isEqualTo("Awa M.");
        assertThat(r.phoneNumber()).isNull();
        assertThat(r.email()).isNull();
    }

    @Test
    void thePersonSeesTheirOwnContacts() {
        var r = ActorIdentityController.toResponse(summary, who(actor));
        assertThat(r.phoneNumber()).isEqualTo("+237690000001");
        assertThat(r.email()).isEqualTo("awa@example.org");
    }

    @Test
    void theBatchIsBounded() {
        assertThat(ActorIdentityController.MAX_BATCH).isLessThanOrEqualTo(50);
    }
}
