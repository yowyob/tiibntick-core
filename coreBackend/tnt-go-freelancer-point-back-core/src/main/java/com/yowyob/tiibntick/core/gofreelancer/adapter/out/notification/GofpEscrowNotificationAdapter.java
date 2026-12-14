package com.yowyob.tiibntick.core.gofreelancer.adapter.out.notification;

import com.yowyob.tiibntick.core.billing.wallet.application.port.out.IEscrowNotificationPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.PushNotificationPort;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpNotificationTemplates;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/**
 * Tells the payer and the courier what happened to the money of their delivery. Kept lean on purpose: the payer who
 * has just confirmed the payment in the app is not told it was secured; money that moves, comes back or is frozen is
 * critical (inbox, live, push, and WhatsApp / SMS / e-mail when a contact is known), a settled payment is plain
 * information for the payer.
 */
@Component
public class GofpEscrowNotificationAdapter implements IEscrowNotificationPort {

    private final PushNotificationPort notifications;

    public GofpEscrowNotificationAdapter(PushNotificationPort notifications) {
        this.notifications = notifications;
    }

    @Override
    public Mono<Void> notify(Event event, UUID tenantId, UUID deliveryId, UUID payerUserId, UUID courierUserId,
                             BigDecimal amount, String currency) {
        Map<String, Object> params = Map.of(
                "amount", amount == null ? "" : amount.stripTrailingZeros().toPlainString(),
                "currency", currency == null ? "" : currency);
        return switch (event) {
            case HELD -> to(tenantId, courierUserId, "IMPORTANT", GofpNotificationTemplates.PAYMENT_HELD, params);
            case RELEASED -> Mono.when(
                    to(tenantId, courierUserId, "CRITICAL", GofpNotificationTemplates.PAYMENT_RELEASED, params),
                    to(tenantId, payerUserId, "INFO", GofpNotificationTemplates.PAYMENT_RELEASED_PAYER, params));
            case REFUNDED -> Mono.when(
                    to(tenantId, payerUserId, "CRITICAL", GofpNotificationTemplates.PAYMENT_REFUNDED, params),
                    to(tenantId, courierUserId, "IMPORTANT", GofpNotificationTemplates.PAYMENT_REFUNDED_COURIER, params));
            case FROZEN -> Mono.when(
                    to(tenantId, payerUserId, "CRITICAL", GofpNotificationTemplates.PAYMENT_FROZEN, params),
                    to(tenantId, courierUserId, "CRITICAL", GofpNotificationTemplates.PAYMENT_FROZEN, params));
        };
    }

    private Mono<Void> to(UUID tenantId, UUID userId, String kind, String key, Map<String, Object> params) {
        return userId == null ? Mono.empty()
                : notifications.notifyUser(tenantId, userId, kind, key, params, null, null, null);
    }
}
