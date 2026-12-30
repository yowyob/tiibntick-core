package com.yowyob.tiibntick.common.net;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ClientAddressTest {

    @Test
    void aForgedLeftEntryDoesNotChangeTheAddress() {
        // the client sends "1.2.3.4", the single trusted proxy appends the address it saw
        assertThat(ClientAddress.resolve("1.2.3.4, 203.0.113.9", "10.0.0.1", 1)).isEqualTo("203.0.113.9");
        assertThat(ClientAddress.resolve("6.6.6.6, 1.2.3.4, 203.0.113.9", "10.0.0.1", 1)).isEqualTo("203.0.113.9");
    }

    @Test
    void severalProxiesCountFromTheRight() {
        assertThat(ClientAddress.resolve("forged, 203.0.113.9, 10.1.1.1", "10.0.0.1", 2)).isEqualTo("203.0.113.9");
    }

    @Test
    void noProxyMeansTheHeaderIsIgnored() {
        assertThat(ClientAddress.resolve("1.2.3.4", "203.0.113.9", 0)).isEqualTo("203.0.113.9");
    }

    @Test
    void withoutHeaderTheSocketAddressIsUsed() {
        assertThat(ClientAddress.resolve(null, "203.0.113.9", 1)).isEqualTo("203.0.113.9");
        assertThat(ClientAddress.resolve(" ", "203.0.113.9", 1)).isEqualTo("203.0.113.9");
    }

    @Test
    void aHeaderShorterThanTheProxyCountFallsBackToTheFirstEntry() {
        assertThat(ClientAddress.resolve("203.0.113.9", "10.0.0.1", 2)).isEqualTo("203.0.113.9");
    }
}
