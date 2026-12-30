package com.yowyob.tiibntick.core.notify.infrastructure.messaging;

import com.yowyob.tiibntick.core.notify.domain.model.FreelancerOrgNotificationTemplates;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Contact;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification;
import com.yowyob.tiibntick.core.notify.application.port.out.IOrgRecipientPort;
import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import com.yowyob.tiibntick.common.kafka.ReactiveListenerSupport;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;

/**
 * Kafka consumer for FreelancerOrganization lifecycle events.
 *
 * <p>
 * Listens to admin and organization events from tnt-administration-core and
 * tnt-organization-core and tells the person concerned through {@link INotifyUserUseCase} (the automatic sending
 * engine: rules catalogue, de-duplication, sobriety, durable outbox with retries — D-334). The organization an event
 * names is resolved to its owner ({@link IOrgRecipientPort}); the channels follow the {@link Kind} of the message and the
 * language is the one of the person's account.
 * </p>
 *
 * <p>
 * Consumed topics:
 * <ul>
 * <li>{@code tnt.admin.freelancer_org.kyc_approved} — KYC approved / level
 * upgraded</li>
 * <li>{@code tnt.admin.freelancer_org.kyc_rejected} — KYC rejected</li>
 * <li>{@code tnt.admin.freelancer_org.suspended} — FreelancerOrg suspended</li>
 * <li>{@code tnt.admin.freelancer_org.unsuspended} — FreelancerOrg
 * unsuspended</li>
 * <li>{@code DeliveryFreelancerOrgAssigned} of {@code tnt.delivery.events} (lot L8, was
 * {@code tnt.delivery.freelancer_org.assigned}) — FreelancerOrg assigned to delivery</li>
 * <li>{@code tnt.billing.template.applied} — Billing template applied</li>
 * </ul>
 *
 * <p>
 * Each listener awaits its notification work (lot L7); a failure is retried, then dead-lettered to
 * {@code tnt.dlq}.
 *
 * @author MANFOUO Braun
 */
@Component
public class FreelancerOrgKafkaEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(FreelancerOrgKafkaEventConsumer.class);

    /** Label of the inbox application the freelance organizations read their messages in. */
    static final String INBOX_APPLICATION = "tiibntick-go";

    private final INotifyUserUseCase notifier;
    private final IOrgRecipientPort recipients;
    private final ObjectMapper objectMapper;
    private final NotifyProperties properties;
    private final ReactiveListenerSupport listenerSupport;

    public FreelancerOrgKafkaEventConsumer(INotifyUserUseCase notifier,
            IOrgRecipientPort recipients,
            @Qualifier("tntObjectMapper") ObjectMapper objectMapper,
            NotifyProperties properties,
            ReactiveListenerSupport listenerSupport) {
        this.notifier = notifier;
        this.recipients = recipients;
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.listenerSupport = listenerSupport;
    }

    // ── KYC Approved (FreelancerOrg verified or level upgraded) ──────────────

    /**
     * Handles KYC approval events for FreelancerOrg: tells the owner (IMPORTANT). If the KYC_LEVEL is FULL the message is
     * KYC_LEVEL_UPGRADED; otherwise FREELANCER_ORG_VERIFIED.
     */
    @KafkaListener(topics = com.yowyob.tiibntick.common.kafka.TntTopics.ADMIN_FREELANCER_ORG_KYC_APPROVED, groupId = "${tnt.kafka.consumer.groups.notify:tnt-notify-core}", containerFactory = "notifyKafkaListenerContainerFactory")
    public void handleKycApproved(ConsumerRecord<String, String> record) {
        log.info("Received tnt.admin.freelancer_org.kyc_approved key={}", record.key());
        parseAndDispatch(record.value(), (json) -> {
            String orgId = jsonText(json, "orgId");
            String kycLevel = jsonText(json, "KYC_LEVEL");
            String templateKey = "FULL".equals(kycLevel)
                    ? "notify.freelancer_org.kyc_level_upgraded"
                    : "notify.freelancer_org.verified";
            return toOwner(json, orgId, templateKey, Kind.IMPORTANT,
                    Map.of("orgId", nullSafe(orgId), "kycLevel", nullSafe(kycLevel)));
        });
    }

    // ── KYC Rejected ─────────────────────────────────────────────────────────

    @KafkaListener(topics = com.yowyob.tiibntick.common.kafka.TntTopics.ADMIN_FREELANCER_ORG_KYC_REJECTED, groupId = "${tnt.kafka.consumer.groups.notify:tnt-notify-core}", containerFactory = "notifyKafkaListenerContainerFactory")
    public void handleKycRejected(ConsumerRecord<String, String> record) {
        log.info("Received tnt.admin.freelancer_org.kyc_rejected key={}", record.key());
        parseAndDispatch(record.value(), (json) -> {
            String orgId = jsonText(json, "orgId");
            return toOwner(json, orgId, "notify.freelancer_org.kyc_rejected", Kind.CRITICAL,
                    Map.of("orgId", nullSafe(orgId), "reason", nullSafe(jsonText(json, "reason"))));
        });
    }

    // ── FreelancerOrg Suspended ───────────────────────────────────────────────

    @KafkaListener(topics = com.yowyob.tiibntick.common.kafka.TntTopics.ADMIN_FREELANCER_ORG_SUSPENDED, groupId = "${tnt.kafka.consumer.groups.notify:tnt-notify-core}", containerFactory = "notifyKafkaListenerContainerFactory")
    public void handleOrgSuspended(ConsumerRecord<String, String> record) {
        log.info("Received tnt.admin.freelancer_org.suspended key={}", record.key());
        parseAndDispatch(record.value(), (json) -> {
            String orgId = jsonText(json, "orgId");
            return toOwner(json, orgId, "notify.freelancer_org.suspended", Kind.CRITICAL,
                    Map.of("orgId", nullSafe(orgId), "reason", nullSafe(jsonText(json, "reason"))));
        });
    }

    // ── FreelancerOrg Unsuspended ─────────────────────────────────────────────

    @KafkaListener(topics = com.yowyob.tiibntick.common.kafka.TntTopics.ADMIN_FREELANCER_ORG_UNSUSPENDED, groupId = "${tnt.kafka.consumer.groups.notify:tnt-notify-core}", containerFactory = "notifyKafkaListenerContainerFactory")
    public void handleOrgUnsuspended(ConsumerRecord<String, String> record) {
        log.info("Received tnt.admin.freelancer_org.unsuspended key={}", record.key());
        parseAndDispatch(record.value(), (json) -> {
            String orgId = jsonText(json, "orgId");
            return toOwner(json, orgId, "notify.freelancer_org.unsuspended", Kind.IMPORTANT,
                    Map.of("orgId", nullSafe(orgId)));
        });
    }

    // ── FreelancerOrg Assigned to Delivery ───────────────────────────────────

    static final String FREELANCER_ORG_ASSIGNED = "DeliveryFreelancerOrgAssigned";

    /**
     * Handles FreelancerOrg assignment to a delivery ({@code DeliveryFreelancerOrgAssigned}; other event types and
     * legacy records are ignored). Tells the owner of the org (IMPORTANT); when the role is SUB_DELIVERER and the
     * delivery has a courier, the sub-deliverer too.
     */
    @KafkaListener(topics = com.yowyob.tiibntick.common.kafka.TntTopics.DELIVERY_EVENTS, groupId = "${tnt.kafka.consumer.groups.notify:tnt-notify-core}", containerFactory = "notifyKafkaListenerContainerFactory")
    public void handleFreelancerOrgAssigned(ConsumerRecord<String, String> record) throws Exception {
        JsonNode event = objectMapper.readTree(record.value());
        if (!com.yowyob.tiibntick.common.kafka.TntAggregateEvent.isAggregateEvent(event)
                || !FREELANCER_ORG_ASSIGNED.equals(event.path("eventType").asText())) {
            return;
        }
        log.info("Received DeliveryFreelancerOrgAssigned key={}", record.key());
        JsonNode delivery = event.path("payload");
        String deliveryId = event.path("aggregateId").asText();
        String freelancerOrgId = jsonText(delivery, "freelancerOrgId");
        String freelancerRole = jsonText(event.path("details"), "role");

        Mono<?> work = toOwner(event, freelancerOrgId,
                FreelancerOrgNotificationTemplates.FREELANCER_ORG_DELIVERY_ASSIGNED, Kind.IMPORTANT,
                Map.of("deliveryId", nullSafe(deliveryId), "freelancerOrgId", nullSafe(freelancerOrgId)));

        // If SUB_DELIVERER is assigned, tell them specifically
        String subDelivererId = jsonText(delivery, "courierId");
        if ("SUB_DELIVERER".equals(freelancerRole) && subDelivererId != null && !subDelivererId.isBlank()) {
            work = work.then(toPerson(event, subDelivererId,
                    FreelancerOrgNotificationTemplates.SUB_DELIVERER_DELIVERY_ASSIGNED, Kind.IMPORTANT,
                    Map.of("deliveryId", nullSafe(deliveryId), "orgId", nullSafe(freelancerOrgId))));
        }
        listenerSupport.await(work.then());
    }

    // ── Billing Template Applied ──────────────────────────────────────────────

    @KafkaListener(topics = com.yowyob.tiibntick.common.kafka.TntTopics.BILLING_TEMPLATE_APPLIED, groupId = "${tnt.kafka.consumer.groups.notify:tnt-notify-core}", containerFactory = "notifyKafkaListenerContainerFactory")
    public void handleBillingTemplateApplied(ConsumerRecord<String, String> record) {
        log.info("Received tnt.billing.template.applied key={}", record.key());
        parseAndDispatch(record.value(), (json) -> {
            // TemplateAppliedEvent (tnt-billing-templates, via the outbox) names them ownerActorId /
            // createdPolicyId; actorId / policyId are kept for any producer using the short names.
            String actorId = firstNonNull(jsonText(json, "actorId"), jsonText(json, "ownerActorId"));
            String templateCode = jsonText(json, "templateCode");
            String policyId = firstNonNull(jsonText(json, "policyId"), jsonText(json, "createdPolicyId"));
            return toPerson(json, actorId, "notify.billing.template_applied", Kind.INFO,
                    Map.of("actorId", nullSafe(actorId),
                            "templateCode", nullSafe(templateCode),
                            "policyId", nullSafe(policyId)));
        });
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    @FunctionalInterface
    private interface NotifSupplier {
        Mono<?> supply(JsonNode json) throws Exception;
    }

    /**
     * Lot L7 (spec §3.10): the notification work is awaited on the container thread; an unreadable record or a
     * failed send reaches the container (retries, then {@code tnt.dlq}) instead of being logged and lost.
     * Delivery is at least once: a retry after a partial failure may resend a channel that had succeeded.
     */
    private void parseAndDispatch(String payload, NotifSupplier supplier) {
        listenerSupport.await(Mono.fromCallable(
                        () -> com.yowyob.tiibntick.common.kafka.EventPayloads.parse(objectMapper, payload))
                .flatMap(json -> Mono.defer(() -> {
                    try {
                        return supplier.supply(json);
                    } catch (Exception e) {
                        return Mono.error(e);
                    }
                })));
    }

    /** Tells the owner of the organization {@code orgId}; nobody found = nothing sent (logged), the event is not an error. */
    private Mono<Void> toOwner(JsonNode event, String orgId, String templateKey, Kind kind, Map<String, Object> params) {
        UUID org = uuid(orgId);
        if (org == null) {
            log.warn("Notification {} not sent: organization id '{}' is not a UUID", templateKey, orgId);
            return Mono.empty();
        }
        return recipients.ownerOf(org)
                .switchIfEmpty(Mono.defer(() -> {
                    log.warn("Notification {} not sent: no owner found for organization {}", templateKey, org);
                    return Mono.empty();
                }))
                .flatMap(user -> send(event, user, templateKey, kind, params));
    }

    /** Tells the person behind an actor id (or account id); nobody found = nothing sent (logged). */
    private Mono<Void> toPerson(JsonNode event, String actorOrUserId, String templateKey, Kind kind,
                                Map<String, Object> params) {
        UUID id = uuid(actorOrUserId);
        if (id == null) {
            log.warn("Notification {} not sent: recipient id '{}' is not a UUID", templateKey, actorOrUserId);
            return Mono.empty();
        }
        return recipients.personOf(id)
                .switchIfEmpty(Mono.defer(() -> {
                    log.warn("Notification {} not sent: no person found for {}", templateKey, id);
                    return Mono.empty();
                }))
                .flatMap(user -> send(event, user, templateKey, kind, params));
    }

    private Mono<Void> send(JsonNode event, UUID userId, String templateKey, Kind kind, Map<String, Object> params) {
        return notifier.notifyUser(new UserNotification(resolveTenantId(event), resolveOrganizationId(event), userId,
                        INBOX_APPLICATION, templateKey, params, kind, Contact.NONE, Map.of("type", templateKey)))
                .then();
    }

    private static UUID uuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(value.trim());
        } catch (IllegalArgumentException notAUuid) {
            return null;
        }
    }

    private String jsonText(JsonNode json, String field) {
        JsonNode node = json.get(field);
        return (node != null && !node.isNull()) ? node.asText() : null;
    }

    /**
     * Reads the publishing module's {@code tenantId} field off the event
     * envelope, falling back to {@code tnt.notify.kernel.default-tenant-id}
     * when absent — this Kafka consumer has no HTTP request/JWT to read
     * X-Tenant-Id from, and the Kernel notification engine requires one.
     */
    private String resolveTenantId(JsonNode json) {
        String tenantId = jsonText(json, "tenantId");
        return tenantId != null ? tenantId : properties.getKernel().getDefaultTenantId();
    }

    private String resolveOrganizationId(JsonNode json) {
        String organizationId = jsonText(json, "organizationId");
        return organizationId != null ? organizationId : properties.getKernel().getDefaultOrganizationId();
    }

    private static String firstNonNull(String first, String second) {
        return first != null ? first : second;
    }

    private String nullSafe(String val) {
        return val != null ? val : "";
    }
}
