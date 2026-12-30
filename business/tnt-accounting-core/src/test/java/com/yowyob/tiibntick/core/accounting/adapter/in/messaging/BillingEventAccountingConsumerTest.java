package com.yowyob.tiibntick.core.accounting.adapter.in.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.accounting.application.service.KernelBookkeepingService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Audit 2026-12-25, REA-005: an unreadable or incomplete accounting event goes to the dead-letter topic, not to oblivion. */
@DisplayName("REA-005 — événements comptables illisibles ou incomplets")
class BillingEventAccountingConsumerTest {

    @SuppressWarnings("unchecked")
    private BillingEventAccountingConsumer consumer(KernelBookkeepingService bookkeeping) {
        ObjectProvider<com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable(org.mockito.ArgumentMatchers.any())).thenReturn(
                com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport.withDefaultTimeout());
        return new BillingEventAccountingConsumer(bookkeeping, new ObjectMapper(), provider);
    }

    @Test
    void anUnreadableMessageIsRaisedToTheErrorHandler() {
        KernelBookkeepingService bookkeeping = mock(KernelBookkeepingService.class);
        assertThatThrownBy(() -> consumer(bookkeeping).onInvoicePaid(
                new ConsumerRecord<>("tnt.billing.invoice.paid", 0, 7L, "k", "{not json")))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(bookkeeping);
    }

    @Test
    void aMessageWithoutIdentifierIsRaisedToTheErrorHandler() {
        KernelBookkeepingService bookkeeping = mock(KernelBookkeepingService.class);
        assertThatThrownBy(() -> consumer(bookkeeping).onCommissionCalculated(
                new ConsumerRecord<>("tnt.billing.wallet.commission.calculated", 0, 8L, "k", "{\"amount\":10}")))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(bookkeeping);
    }
}
