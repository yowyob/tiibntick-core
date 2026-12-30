package com.yowyob.tiibntick.core.gofreelancer.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Go login logs (GOFPM-013)")
class AuthApplicationServiceLogoutTest {

    @Test
    @DisplayName("the address typed at login appears in the logs only as a short fingerprint")
    void emailIsFingerprinted() {
        String f = AuthApplicationService.fingerprint("Paul@Example.org");
        assertThat(f).hasSize(8).doesNotContain("@");
        assertThat(AuthApplicationService.fingerprint(" paul@example.org ")).isEqualTo(f);
        assertThat(AuthApplicationService.fingerprint(null)).isEqualTo("(none)");
    }
}
