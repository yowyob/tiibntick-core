package com.yowyob.tiibntick.core.gofreelancer.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.relational.core.mapping.Column;

@DisplayName("Recipient e-mail kept on the delivery need (LA-1ter, D-310)")
class NeedRecipientEmailTest {

    @Test
    @DisplayName("a typed address is stripped and kept as typed; a blank or malformed one is dropped, never an error")
    void emailIsCleaned() {
        assertThat(DeliveryNeedApplicationService.emailOf("  Marie@Example.org ")).isEqualTo("Marie@Example.org");
        assertThat(DeliveryNeedApplicationService.emailOf(null)).isNull();
        assertThat(DeliveryNeedApplicationService.emailOf("   ")).isNull();
        assertThat(DeliveryNeedApplicationService.emailOf("marie")).isNull();
        assertThat(DeliveryNeedApplicationService.emailOf("marie@")).isNull();
        assertThat(DeliveryNeedApplicationService.emailOf("a b@c.d")).isNull();
        assertThat(DeliveryNeedApplicationService.emailOf("a@b.c" + "x".repeat(260))).isNull();
    }

    @Test
    @DisplayName("the e-mail is a stored column of the need (it used to be transient, so no recipient account was ever found)")
    void theColumnIsMapped() throws Exception {
        var field = DeliveryNeed.class.getDeclaredField("recipientEmail");
        assertThat(field.getAnnotation(Column.class)).isNotNull();
        assertThat(field.getAnnotation(Column.class).value()).isEqualTo("recipient_email");
        assertThat(field.isAnnotationPresent(org.springframework.data.annotation.Transient.class)).isFalse();
    }
}
