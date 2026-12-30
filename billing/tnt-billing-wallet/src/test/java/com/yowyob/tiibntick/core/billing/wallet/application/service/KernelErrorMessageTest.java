package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/** BIL-030: what the Kernel answered is never copied into the message the client reads. */
class KernelErrorMessageTest {

    @Test
    void refusalMessageHasNoKernelBody() {
        WebClientResponseException refused = WebClientResponseException.create(422, "Unprocessable", null,
                "{\"detail\":\"internal table wallet_x constraint\"}".getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8);

        Throwable mapped = EscrowService.kernelError(refused);

        assertThat(mapped).isInstanceOf(WalletSettlementException.class);
        assertThat(mapped.getMessage()).contains("422").doesNotContain("wallet_x").doesNotContain("detail");
        assertThat(((WalletSettlementException) mapped).getCode()).isEqualTo(WalletSettlementException.KERNEL_REFUSED);
    }

    @Test
    void unavailableMessageHasNoCause() {
        Throwable mapped = EscrowService.kernelError(new IllegalStateException("connect to 10.0.0.7:8080 refused"));

        assertThat(mapped.getMessage()).doesNotContain("10.0.0.7");
        assertThat(((WalletSettlementException) mapped).getCode()).isEqualTo(WalletSettlementException.KERNEL_UNAVAILABLE);
    }
}
