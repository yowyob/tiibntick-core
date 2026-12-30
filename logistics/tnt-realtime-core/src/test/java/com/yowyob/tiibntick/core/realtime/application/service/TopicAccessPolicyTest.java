package com.yowyob.tiibntick.core.realtime.application.service;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.realtime.application.port.out.IDeliveryTopicAccess;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import reactor.core.publisher.Mono;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Audit 2026-12-25, F1/F3 (LOG-001, LOG-002): a WebSocket subscription is only given to who may read the topic. */
@DisplayName("F1 — abonnements temps réel : une porte par famille de sujets")
class TopicAccessPolicyTest {

    private final UUID me = UUID.randomUUID();
    private final UUID tenant = UUID.randomUUID();
    private final IDeliveryTopicAccess deliveries = mock(IDeliveryTopicAccess.class);

    @SuppressWarnings("unchecked")
    private final ObjectProvider<IDeliveryTopicAccess> provider = mock(ObjectProvider.class);

    private TopicAccessPolicy policy() {
        when(provider.getIfAvailable()).thenReturn(deliveries);
        return new TopicAccessPolicy(provider);
    }

    private TntSecurityContext ctx() {
        return TntSecurityContext.builder().userId(me).tenantId(tenant).authenticated(true).build();
    }

    private boolean may(String destination) {
        return policy().mayListen(ctx(), destination).block();
    }

    @Test
    @DisplayName("sujets personnels : le sien seulement")
    void personalTopics() {
        assertThat(may("/topic/user/" + me)).isTrue();
        assertThat(may("/topic/user/" + UUID.randomUUID())).isFalse();
        assertThat(may("/topic/presence/" + tenant)).isTrue();
        assertThat(may("/topic/presence/" + UUID.randomUUID())).isFalse();
    }

    @Test
    @DisplayName("sujets de livraison : la décision revient au service de la livraison")
    void deliveryTopicsAskTheDeliveryOwner() {
        UUID delivery = UUID.randomUUID();
        when(deliveries.mayFollow(any(), org.mockito.ArgumentMatchers.eq(delivery.toString()))).thenReturn(Mono.just(true));
        when(deliveries.mayFollow(any(), org.mockito.ArgumentMatchers.eq("other"))).thenReturn(Mono.just(false));
        assertThat(may("/topic/delivery/" + delivery)).isTrue();
        assertThat(may("/topic/delivery/other")).isFalse();
    }

    @Test
    @DisplayName("sans service de livraison, sans session complète, ou sujet inconnu : refus")
    void everythingElseIsDenied() {
        when(provider.getIfAvailable()).thenReturn(null);
        TopicAccessPolicy noDelivery = new TopicAccessPolicy(provider);
        assertThat(noDelivery.mayListen(ctx(), "/topic/delivery/x").block()).isFalse();
        assertThat(noDelivery.mayListen(null, "/topic/user/" + me).block()).isFalse();
        TntSecurityContext anonymous = TntSecurityContext.builder().build();
        assertThat(noDelivery.mayListen(anonymous, "/topic/user/" + me).block()).isFalse();
        assertThat(may("/topic/unknown/abc")).isFalse();
        assertThat(may("/queue/whatever")).isFalse();
        assertThat(may("/topic/user")).isFalse();
    }
}
