package com.yowyob.tiibntick.core.gofreelancer.adapter.out.notification;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GofpNotifyEmailAdapterAddressTest {

    @Test
    void aProvisionedPlaceholderIsNotAMailbox() {
        assertThat(GofpNotifyEmailAdapter.isDeliverable("user+abc@gofp.provisioned")).isFalse();
        assertThat(GofpNotifyEmailAdapter.isDeliverable("User+abc@GOFP.PROVISIONED")).isFalse();
        assertThat(GofpNotifyEmailAdapter.isDeliverable(" ")).isFalse();
        assertThat(GofpNotifyEmailAdapter.isDeliverable(null)).isFalse();
        assertThat(GofpNotifyEmailAdapter.isDeliverable("jo@gmail.com")).isTrue();
    }
}
