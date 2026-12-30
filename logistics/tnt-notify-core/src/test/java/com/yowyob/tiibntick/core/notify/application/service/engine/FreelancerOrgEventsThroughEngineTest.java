package com.yowyob.tiibntick.core.notify.application.service.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.application.port.out.IOrgRecipientPort;
import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import com.yowyob.tiibntick.core.notify.domain.model.OutboxEntry;
import com.yowyob.tiibntick.core.notify.infrastructure.messaging.FreelancerOrgKafkaEventConsumer;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

/**
 * The freelance-organization events (D-334) travel through the REAL {@link NotificationEngine}: the organization an
 * event names is resolved to its owner, the message is a {@code UserNotification} of the right kind with the stored
 * template key, and it lands in the outbox like every other message (nothing is sent directly any more).
 */
@DisplayName("Freelance organization events through the real notification engine")
class FreelancerOrgEventsThroughEngineTest {

    private final FakeOutbox store = new FakeOutbox();
    private final FakeControl control = new FakeControl();
    private final RecordingNotifier notifier = new RecordingNotifier();
    private final UUID tenant = UUID.randomUUID();
    private final UUID org = UUID.randomUUID();
    private final UUID owner = UUID.randomUUID();
    private final UUID courierActor = UUID.randomUUID();
    private final UUID courierUser = UUID.randomUUID();
    private FreelancerOrgKafkaEventConsumer consumer;

    @BeforeEach
    void setUp() {
        control.settings = new NotifySettings(true, Set.of(), false, 22, 6, "Africa/Douala", 20, 3, 300, 30, 3, 30, 30, 10);
        NotificationEngine engine = new NotificationEngine(notifier, store, control,
                new ObjectMapper().findAndRegisterModules(), null);
        IOrgRecipientPort recipients = new IOrgRecipientPort() {
            @Override public Mono<UUID> ownerOf(UUID organizationId) {
                return org.equals(organizationId) ? Mono.just(owner) : Mono.empty();
            }
            @Override public Mono<UUID> personOf(UUID actorOrUserId) {
                return courierActor.equals(actorOrUserId) ? Mono.just(courierUser) : Mono.empty();
            }
        };
        consumer = new FreelancerOrgKafkaEventConsumer(engine, recipients, new ObjectMapper(), new NotifyProperties(),
                ReactiveListenerSupport.withDefaultTimeout());
    }

    private static ConsumerRecord<String, String> record(String topic, String json) {
        return new ConsumerRecord<>(topic, 0, 0L, "k", json);
    }

    private String admin(String extra) {
        return "{\"tenantId\":\"" + tenant + "\",\"orgId\":\"" + org + "\",\"adminId\":\"" + UUID.randomUUID() + "\""
                + extra + "}";
    }

    @Test
    @DisplayName("verification: the owner (not the organization id) gets an IMPORTANT message, inbox + live + push")
    void verified() {
        consumer.handleKycApproved(record("tnt.admin.freelancer_org.kyc_approved", admin(",\"KYC_LEVEL\":\"BASIC\"")));

        var sent = notifier.only();
        assertThat(sent.notification().userId()).isEqualTo(owner);
        assertThat(sent.notification().tenantId()).isEqualTo(tenant.toString());
        assertThat(sent.notification().templateKey()).isEqualTo("notify.freelancer_org.verified");
        assertThat(sent.notification().kind()).isEqualTo(Kind.IMPORTANT);
        assertThat(sent.notification().params()).containsEntry("kycLevel", "BASIC");
        assertThat(sent.channels()).containsExactly("IN_APP", "WEBSOCKET", "PUSH");
        assertThat(store.rows).singleElement().satisfies(r -> assertThat(r.status()).isEqualTo(OutboxEntry.Status.SENT));
    }

    @Test
    @DisplayName("full KYC level: the upgrade message")
    void upgraded() {
        consumer.handleKycApproved(record("tnt.admin.freelancer_org.kyc_approved", admin(",\"KYC_LEVEL\":\"FULL\"")));
        assertThat(notifier.only().notification().templateKey()).isEqualTo("notify.freelancer_org.kyc_level_upgraded");
    }

    @Test
    @DisplayName("rejection and suspension are CRITICAL and carry the reason")
    void rejectedAndSuspended() {
        consumer.handleKycRejected(record("tnt.admin.freelancer_org.kyc_rejected", admin(",\"reason\":\"blurred ID\"")));
        consumer.handleOrgSuspended(record("tnt.admin.freelancer_org.suspended", admin(",\"reason\":\"complaints\"")));

        assertThat(notifier.sent).hasSize(2);
        assertThat(notifier.sent.get(0).notification().templateKey()).isEqualTo("notify.freelancer_org.kyc_rejected");
        assertThat(notifier.sent.get(0).notification().params()).containsEntry("reason", "blurred ID");
        assertThat(notifier.sent.get(1).notification().templateKey()).isEqualTo("notify.freelancer_org.suspended");
        assertThat(notifier.sent).allSatisfy(s -> {
            assertThat(s.notification().kind()).isEqualTo(Kind.CRITICAL);
            assertThat(s.notification().userId()).isEqualTo(owner);
        });
    }

    @Test
    @DisplayName("lifting the suspension: IMPORTANT message to the owner")
    void unsuspended() {
        consumer.handleOrgUnsuspended(record("tnt.admin.freelancer_org.unsuspended", admin("")));
        var sent = notifier.only();
        assertThat(sent.notification().templateKey()).isEqualTo("notify.freelancer_org.unsuspended");
        assertThat(sent.notification().kind()).isEqualTo(Kind.IMPORTANT);
    }

    @Test
    @DisplayName("an organization without a known owner: nothing is sent and the listener does not fail")
    void unknownOwner() {
        String stranger = "{\"tenantId\":\"" + tenant + "\",\"orgId\":\"" + UUID.randomUUID() + "\"}";
        consumer.handleOrgUnsuspended(record("tnt.admin.freelancer_org.unsuspended", stranger));
        consumer.handleOrgUnsuspended(record("tnt.admin.freelancer_org.unsuspended", "{\"orgId\":\"not-a-uuid\"}"));
        assertThat(notifier.sent).isEmpty();
        assertThat(store.rows).isEmpty();
    }

    @Test
    @DisplayName("delivery assigned to an organization: the owner, and the sub-deliverer when that is the role")
    void deliveryAssigned() {
        String event = "{\"schemaVersion\":1,\"eventId\":\"" + UUID.randomUUID() + "\",\"eventType\":\"DeliveryFreelancerOrgAssigned\",\"aggregateType\":\"Delivery\","
                + "\"aggregateId\":\"d-1\",\"tenantId\":\"" + tenant + "\",\"details\":{\"role\":\"SUB_DELIVERER\"},"
                + "\"payload\":{\"freelancerOrgId\":\"" + org + "\",\"courierId\":\"" + courierActor + "\"}}";
        try {
            consumer.handleFreelancerOrgAssigned(record("tnt.delivery.events", event));
        } catch (Exception e) {
            throw new AssertionError(e);
        }
        List<RecordingNotifier.Sent> sent = notifier.sent;
        assertThat(sent).hasSize(2);
        assertThat(sent.get(0).notification().userId()).isEqualTo(owner);
        assertThat(sent.get(0).notification().templateKey()).isEqualTo("notify.freelancer_org.delivery_assigned");
        assertThat(sent.get(1).notification().userId()).isEqualTo(courierUser);
        assertThat(sent.get(1).notification().templateKey()).isEqualTo("notify.sub_deliverer.delivery_assigned");
        assertThat(sent).allSatisfy(s -> assertThat(s.notification().kind()).isEqualTo(Kind.IMPORTANT));
    }

    @Test
    @DisplayName("billing template applied: INFO to the person behind the actor id, short and long field names")
    void billingTemplateApplied() {
        consumer.handleBillingTemplateApplied(record("tnt.billing.template.applied",
                "{\"tenantId\":\"" + tenant + "\",\"ownerActorId\":\"" + courierActor
                        + "\",\"templateCode\":\"STD\",\"createdPolicyId\":\"p-9\"}"));
        var sent = notifier.only();
        assertThat(sent.notification().userId()).isEqualTo(courierUser);
        assertThat(sent.notification().kind()).isEqualTo(Kind.INFO);
        assertThat(sent.notification().params()).isEqualTo(Map.of("actorId", courierActor.toString(),
                "templateCode", "STD", "policyId", "p-9"));
        assertThat(sent.channels()).containsExactly("IN_APP", "WEBSOCKET");
    }

    @Test
    @DisplayName("the same message twice in a row is sent once (the engine's de-duplication)")
    void deduplicated() {
        // the stand-in outbox answers seenSince from what it stored
        consumer.handleOrgSuspended(record("tnt.admin.freelancer_org.suspended", admin(",\"reason\":\"x\"")));
        consumer.handleOrgSuspended(record("tnt.admin.freelancer_org.suspended", admin(",\"reason\":\"x\"")));
        assertThat(notifier.sent).hasSize(1);
        assertThat(store.rows).singleElement().satisfies(r -> assertThat(r.status()).isEqualTo(OutboxEntry.Status.SENT));
    }
}
