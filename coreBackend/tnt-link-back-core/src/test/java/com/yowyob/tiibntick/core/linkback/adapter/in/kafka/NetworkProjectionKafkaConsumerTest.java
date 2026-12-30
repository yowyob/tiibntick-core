package com.yowyob.tiibntick.core.linkback.adapter.in.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.NetworkNodeProjectionUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.LinkHubSource;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeRefType;
import com.yowyob.tiibntick.core.linkback.domain.model.NodeStatus;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.Acknowledgment;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Link network projection: Kafka side")
class NetworkProjectionKafkaConsumerTest {

    private final NetworkNodeProjectionUseCase projection = mock(NetworkNodeProjectionUseCase.class);
    private final LinkHubSource hubSource = mock(LinkHubSource.class);
    private final Acknowledgment ack = mock(Acknowledgment.class);
    private final NetworkProjectionKafkaConsumer consumer =
            new NetworkProjectionKafkaConsumer(projection, hubSource, new ObjectMapper());

    private static ConsumerRecord<String, String> record(String json) {
        return new ConsumerRecord<>("t", 0, 0L, "k", json);
    }

    @Test
    @DisplayName("only moving actors become nodes: managers are ignored")
    void actorTypeMapping() {
        assertThat(NetworkProjectionKafkaConsumer.refTypeOf("PERMANENT_DELIVERER")).contains(NodeRefType.DELIVERER);
        assertThat(NetworkProjectionKafkaConsumer.refTypeOf("freelancer_sub")).contains(NodeRefType.FREELANCER);
        assertThat(NetworkProjectionKafkaConsumer.refTypeOf("FREELANCER_OWNER")).contains(NodeRefType.FREELANCER);
        assertThat(NetworkProjectionKafkaConsumer.refTypeOf("CLIENT")).contains(NodeRefType.CLIENT);
        assertThat(NetworkProjectionKafkaConsumer.refTypeOf("RELAY_OPERATOR")).contains(NodeRefType.RELAY_OPERATOR);
        assertThat(NetworkProjectionKafkaConsumer.refTypeOf("AGENCY_MANAGER")).isEmpty();
        assertThat(NetworkProjectionKafkaConsumer.refTypeOf("BRANCH_MANAGER")).isEmpty();
        assertThat(NetworkProjectionKafkaConsumer.refTypeOf(null)).isEmpty();
    }

    @Test
    @DisplayName("a location event moves the actor's node, with the event's own time")
    void locationEventIsProjected() {
        UUID tenant = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        when(projection.projectActorPosition(any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        consumer.onActorLocation(record("""
                {"eventId":"%s","actorId":"%s","tenantId":"%s","actorType":"PERMANENT_DELIVERER",
                 "latitude":3.87,"longitude":11.52,"occurredAt":1766000000.5}
                """.formatted(UUID.randomUUID(), actor, tenant)), ack);
        verify(projection).projectActorPosition(eq(tenant), eq(actor), eq(NodeRefType.DELIVERER),
                eq(GeoPoint.of(3.87, 11.52)), eq(Instant.ofEpochMilli(1766000000500L)));
        verify(ack).acknowledge();
    }

    @Test
    @DisplayName("a manager's location is acknowledged and ignored")
    void managerLocationIgnored() {
        consumer.onActorLocation(record("""
                {"actorId":"%s","tenantId":"%s","actorType":"AGENCY_MANAGER","latitude":1.0,"longitude":2.0}
                """.formatted(UUID.randomUUID(), UUID.randomUUID())), ack);
        verify(projection, never()).projectActorPosition(any(), any(), any(), any(), any());
        verify(ack).acknowledge();
    }

    @Test
    @DisplayName("a live GPS fix with a mission is projected as busy; an idle ping without deliverer is ignored")
    void gpsFixIsProjected() {
        UUID tenant = UUID.randomUUID();
        UUID deliverer = UUID.randomUUID();
        when(projection.projectGpsFix(any(), any(), any(), any(), eq(true), any())).thenReturn(Mono.empty());
        consumer.onGpsFix(record("""
                {"tenantId":"%s","delivererId":"%s","missionId":"m1","bearing":45.0,
                 "coordinates":{"latitude":3.5,"longitude":11.0},"occurredAt":[2026,12,24,10,0,0,0]}
                """.formatted(tenant, deliverer)), ack);
        verify(projection).projectGpsFix(tenant, deliverer, GeoPoint.of(3.5, 11.0), 45.0, true,
                Instant.parse("2026-12-24T10:00:00Z"));
        consumer.onGpsFix(record("{\"tenantId\":\"%s\",\"coordinates\":{\"latitude\":1,\"longitude\":2}}".formatted(tenant)), ack);
        verify(projection, never()).projectGpsFix(any(), any(), any(), any(), eq(false), any());
    }

    @Test
    @DisplayName("only ACTIVE keeps an actor operational")
    void statusEventIsProjected() {
        UUID tenant = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        when(projection.projectActorOperational(any(), any(), eq(false))).thenReturn(Mono.empty());
        consumer.onActorStatus(record("""
                {"actorId":"%s","tenantId":"%s","oldStatus":"ACTIVE","newStatus":"SUSPENDED"}
                """.formatted(actor, tenant)), ack);
        verify(projection).projectActorOperational(tenant, actor, false);
        verify(ack).acknowledge();
    }

    @Test
    @DisplayName("a hub update re-reads the hub from the catalogue and projects it")
    void hubEventIsProjected() {
        UUID tenant = UUID.randomUUID();
        UUID hub = UUID.randomUUID();
        var view = new LinkHubSource.HubView(hub, NodeRefType.RELAY_POINT, "R", GeoPoint.of(3.1, 11.1), NodeStatus.ONLINE, 9);
        when(hubSource.findHub(tenant, hub)).thenReturn(Mono.just(view));
        when(projection.projectHub(any(), any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        consumer.onHubUpdated(record("""
                {"hubId":"%s","tenantId":"%s","updateReason":"x"}
                """.formatted(hub, tenant)), ack);
        verify(projection).projectHub(tenant, hub, NodeRefType.RELAY_POINT, "R", GeoPoint.of(3.1, 11.1), NodeStatus.ONLINE, 9);
        verify(ack).acknowledge();
    }

    @Test
    @DisplayName("a malformed message is not acknowledged (it goes to the dead-letter topic)")
    void malformedMessageIsNotAcknowledged() {
        assertThatThrownBy(() -> consumer.onActorLocation(record("not json"), ack))
                .isInstanceOf(IllegalArgumentException.class);
        verify(ack, never()).acknowledge();
    }

    @Test
    @DisplayName("instants are read as epoch seconds, ISO text, or default to now")
    void instantParsing() {
        var mapper = new ObjectMapper();
        assertThat(NetworkProjectionKafkaConsumer.instant(mapper.valueToTree(1766000000L))).isEqualTo(Instant.ofEpochSecond(1766000000L));
        assertThat(NetworkProjectionKafkaConsumer.instant(mapper.valueToTree("2026-12-24T10:00:00Z"))).isEqualTo(Instant.parse("2026-12-24T10:00:00Z"));
        assertThat(NetworkProjectionKafkaConsumer.instant(mapper.valueToTree("garbage"))).isNotNull();
        assertThat(NetworkProjectionKafkaConsumer.instant(mapper.nullNode())).isNotNull();
    }
}
