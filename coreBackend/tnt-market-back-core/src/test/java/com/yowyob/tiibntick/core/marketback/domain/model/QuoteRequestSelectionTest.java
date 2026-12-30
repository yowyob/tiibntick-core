package com.yowyob.tiibntick.core.marketback.domain.model;

import com.yowyob.tiibntick.core.marketback.domain.exception.MarketDomainException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Audit 2026-12-25, LMA-008: an out-of-date response or an expired request cannot be selected. */
@DisplayName("LMA-008 — sélection d'une réponse de devis")
class QuoteRequestSelectionTest {

    private QuoteRequest request() {
        return QuoteRequest.create("t", UUID.randomUUID(), MarketListingId.generate(), UUID.randomUUID(), null, 24);
    }

    @Test
    void aValidResponseIsSelected() {
        QuoteRequest q = request();
        QuoteResponse r = QuoteResponse.create(q.getProviderId(), Money.ofXaf(5000), null, null, 2, "ok", List.of(), 6);
        q.addResponse(r);
        q.selectResponse(r.getId());
        assertThat(q.getSelectedResponseId()).isEqualTo(r.getId());
    }

    @Test
    void aResponseWhoseValidityHasPassedIsRefused() {
        QuoteRequest q = request();
        QuoteResponse stale = QuoteResponse.create(q.getProviderId(), Money.ofXaf(5000), null, null, 2, "ok", List.of(), -1);
        q.addResponse(stale);
        assertThatThrownBy(() -> q.selectResponse(stale.getId()))
                .isInstanceOf(MarketDomainException.class).hasMessageContaining("no longer valid");
    }
}
