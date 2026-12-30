package com.yowyob.tiibntick.core.billing.wallet.application.service;

import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IWalletExceptionLog;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** BIL-006 / BOOT-016: the money cases left to the administrator are counted, stored or not. */
class WalletExceptionMetricsTest {

    @Test
    void storedCaseIsCounted() {
        IWalletExceptionLog store = mock(IWalletExceptionLog.class);
        when(store.report(any())).thenReturn(Mono.empty());
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        WalletExceptionService service = new WalletExceptionService(store);
        service.setMeterRegistry(registry);

        service.report(UUID.randomUUID(), "PAYMENT_UNRECORDED", "ref", null, BigDecimal.TEN, "XAF", "d").block();

        assertThat(registry.get("tnt.wallet.exceptions.total").tag("type", "PAYMENT_UNRECORDED")
                .tag("stored", "true").counter().count()).isEqualTo(1.0);
    }

    @Test
    void caseThatCouldNotBeWrittenIsCountedApart() {
        IWalletExceptionLog store = mock(IWalletExceptionLog.class);
        when(store.report(any())).thenReturn(Mono.error(new IllegalStateException("db down")));
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        WalletExceptionService service = new WalletExceptionService(store);
        service.setMeterRegistry(registry);

        service.report(UUID.randomUUID(), "PAYMENT_UNRECORDED", "ref", null, BigDecimal.TEN, "XAF", "d").block();

        assertThat(registry.get("tnt.wallet.exceptions.total").tag("stored", "false").counter().count())
                .isEqualTo(1.0);
    }

    @Test
    void worksWithoutARegistry() {
        IWalletExceptionLog store = mock(IWalletExceptionLog.class);
        when(store.report(any())).thenReturn(Mono.empty());
        new WalletExceptionService(store).report(UUID.randomUUID(), "T", "r", null, null, null, null).block();
    }
}
