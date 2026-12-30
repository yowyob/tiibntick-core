package com.yowyob.tiibntick.core.marketback.adapter.out.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport;
import com.yowyob.tiibntick.common.kafka.TntAggregateEvent;
import com.yowyob.tiibntick.common.kafka.TntTopics;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketOrderMoneyUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

/**
 * {@code tnt.dispute.events} → the refund a provider refused (D-372). A dispute withdrawn by the client or expired
 * without ruling ends the refund request: the order resumes and the price stays held for the provider. The
 * administrator's own ruling goes through {@code POST /api/v1/admin/market/orders/{id}/refund-ruling} and is not
 * handled here. Events of disputes that no order refers to are ignored.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MarketDisputeConsumer {

    private final IManageMarketOrderMoneyUseCase money;
    private final ObjectMapper objectMapper;
    private final ReactiveListenerSupport listenerSupport;

    @KafkaListener(topics = TntTopics.DISPUTE_EVENTS, groupId = "tnt-market-dispute",
            containerFactory = "marketKafkaListenerContainerFactory")
    public void onDisputeEvent(String payload) throws IOException {
        JsonNode event = objectMapper.readTree(payload);
        if (!TntAggregateEvent.isAggregateEvent(event) || !event.hasNonNull("tenantId")) {
            return;
        }
        String type = event.path("eventType").asText();
        if (!"DisputeClosedWithdrawn".equals(type) && !"DisputeClosedExpired".equals(type)) {
            return;
        }
        UUID disputeId = UUID.fromString(event.path("aggregateId").asText());
        listenerSupport.await(money.onRefundDisputeClosed(disputeId, event.path("tenantId").asText()));
    }
}
