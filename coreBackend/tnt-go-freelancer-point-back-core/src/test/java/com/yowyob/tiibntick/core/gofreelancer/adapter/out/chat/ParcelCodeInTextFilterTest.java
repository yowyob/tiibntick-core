package com.yowyob.tiibntick.core.gofreelancer.adapter.out.chat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("A code typed as text in a parcel chat is hidden (D-343)")
class ParcelCodeInTextFilterTest {

    private final ParcelCodeInTextFilter filter = new ParcelCodeInTextFilter();

    private String parcel(String text) {
        return filter.screen("PARCEL", UUID.randomUUID(), UUID.randomUUID(), text).block();
    }

    @Test
    @DisplayName("six digits on their own are masked, wherever they are in the sentence")
    void masksCodes() {
        assertThat(parcel("Mon code est 482913, merci")).isEqualTo("Mon code est •••, merci".replace("•••", ParcelCodeInTextFilter.MASK));
        assertThat(parcel("482913")).isEqualTo(ParcelCodeInTextFilter.MASK);
        assertThat(parcel("codes 111111 et 222222")).isEqualTo("codes •••••• et ••••••");
    }

    @Test
    @DisplayName("longer or shorter numbers, amounts and distances are left alone")
    void leavesOtherNumbers() {
        assertThat(parcel("Appelez le 677000001")).isEqualTo("Appelez le 677000001");
        assertThat(parcel("Il y en a 12345")).isEqualTo("Il y en a 12345");
        assertThat(parcel("Le prix est 150000 XAF")).isEqualTo("Le prix est 150000 XAF");
        assertThat(parcel("150000FCFA")).isEqualTo("150000FCFA");
        assertThat(parcel("1.234567 euros")).isEqualTo("1.234567 euros");
        assertThat(parcel("Rien à masquer")).isEqualTo("Rien à masquer");
    }

    @Test
    @DisplayName("other conversations (a negotiation) are not touched")
    void onlyParcels() {
        assertThat(filter.screen("ANNOUNCEMENT", UUID.randomUUID(), UUID.randomUUID(), "code 482913").block())
                .isEqualTo("code 482913");
    }
}
