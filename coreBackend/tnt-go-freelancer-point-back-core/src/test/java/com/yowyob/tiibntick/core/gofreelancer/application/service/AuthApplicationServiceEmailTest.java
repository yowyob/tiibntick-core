package com.yowyob.tiibntick.core.gofreelancer.application.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AuthApplicationServiceEmailTest {

    @Test
    void theProvisioningPlaceholderIsNeverShownAsAnAddress() {
        assertThat(AuthApplicationService.realEmailOrNull("user+f458824d-0926-415f-b8e7-d1d4395244fb@gofp.provisioned")).isNull();
        assertThat(AuthApplicationService.realEmailOrNull(" USER+X@GOFP.PROVISIONED ")).isNull();
        assertThat(AuthApplicationService.realEmailOrNull("")).isNull();
        assertThat(AuthApplicationService.realEmailOrNull(null)).isNull();
    }

    @Test
    void aRealAddressIsKept() {
        assertThat(AuthApplicationService.realEmailOrNull("jane@example.org")).isEqualTo("jane@example.org");
    }
}
