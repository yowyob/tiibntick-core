package com.yowyob.tiibntick.core.marketback.adapter.out.messaging;

import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketNotificationPort;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Contact;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;

/**
 * Notification adapter for market events — delegates to tnt-notify-core's automatic sending system
 * ({@link INotifyUserUseCase}). Ported from the standalone tiibntick-market-backend's
 * {@code NotificationClientAdapter}, which was a logging-only stub.
 *
 * <p>Until the notification matrix (D-280) every market message went to the live WebSocket channel only: nothing was
 * kept, a person who was not connected never knew a quote had arrived or an order was paid. Each event now has a kind:
 * a quote, a confirmation or a listing decision asks the person to act ({@code IMPORTANT}: inbox, live, mobile push when
 * away); the payment received by a provider is money ({@code CRITICAL}); a completed order or a published review is
 * information ({@code INFO}). The recipient's language, the retries and the quiet hours are the sending system's.
 * Notification failures are swallowed so a transient Kernel outage never fails the calling market use case.
 *
 * @author MANFOUO Braun
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MarketNotificationAdapter implements IMarketNotificationPort {

    /** Label of the Kernel inbox application the market messages belong to. */
    static final String INBOX_APPLICATION = "tiibntick-market";

    private final INotifyUserUseCase notifier;

    @Override
    public Mono<Void> notifyClientQuoteReceived(String tenantId, UUID clientId, String quoteRequestId, String providerName) {
        return sendNotification(tenantId, clientId, "CLIENT_QUOTE_RECEIVED", Kind.IMPORTANT,
                Map.of("quoteRequestId", quoteRequestId, "providerName", providerName));
    }

    @Override
    public Mono<Void> notifyProviderNewQuoteRequest(String tenantId, UUID providerId, String quoteRequestId, String clientCity) {
        return sendNotification(tenantId, providerId, "PROVIDER_NEW_QUOTE_REQUEST", Kind.IMPORTANT,
                Map.of("quoteRequestId", quoteRequestId, "clientCity", clientCity));
    }

    @Override
    public Mono<Void> notifyOrderConfirmed(String tenantId, UUID clientId, String orderId, String providerName) {
        return sendNotification(tenantId, clientId, "ORDER_CONFIRMED", Kind.IMPORTANT,
                Map.of("orderId", orderId, "providerName", providerName));
    }

    @Override
    public Mono<Void> notifyOrderPaid(String tenantId, UUID providerId, String orderId, long amountXaf) {
        return sendNotification(tenantId, providerId, "ORDER_PAID", Kind.CRITICAL,
                Map.of("orderId", orderId, "amountXaf", String.valueOf(amountXaf)));
    }

    @Override
    public Mono<Void> notifyOrderCompleted(String tenantId, UUID clientId, String orderId) {
        return sendNotification(tenantId, clientId, "ORDER_COMPLETED", Kind.INFO, Map.of("orderId", orderId));
    }

    @Override
    public Mono<Void> notifyReviewPublished(String tenantId, UUID providerId, String reviewId, double rating) {
        return sendNotification(tenantId, providerId, "REVIEW_PUBLISHED", Kind.INFO,
                Map.of("reviewId", reviewId, "rating", String.valueOf(rating)));
    }

    @Override
    public Mono<Void> notifyListingApproved(String tenantId, UUID providerId, String listingId) {
        return sendNotification(tenantId, providerId, "LISTING_APPROVED", Kind.IMPORTANT, Map.of("listingId", listingId));
    }

    @Override
    public Mono<Void> notifyListingRejected(String tenantId, UUID providerId, String listingId, String reason) {
        return sendNotification(tenantId, providerId, "LISTING_REJECTED", Kind.IMPORTANT,
                Map.of("listingId", listingId, "reason", reason));
    }

    @Override
    public Mono<Void> notifyRefundRequested(String tenantId, UUID providerId, String orderId, String reason) {
        return sendNotification(tenantId, providerId, "ORDER_REFUND_REQUESTED", Kind.IMPORTANT,
                Map.of("orderId", orderId, "reason", reason == null ? "" : reason));
    }

    @Override
    public Mono<Void> notifyOrderRefunded(String tenantId, UUID recipientId, String orderId, long amountXaf) {
        return sendNotification(tenantId, recipientId, "ORDER_REFUNDED", Kind.CRITICAL,
                Map.of("orderId", orderId, "amountXaf", String.valueOf(amountXaf)));
    }

    @Override
    public Mono<Void> notifyRefundRefused(String tenantId, UUID clientId, String orderId, String note) {
        return sendNotification(tenantId, clientId, "ORDER_REFUND_REFUSED", Kind.IMPORTANT,
                Map.of("orderId", orderId, "note", note == null ? "" : note));
    }

    @Override
    public Mono<Void> notifyRefundDismissed(String tenantId, UUID clientId, String orderId, String note) {
        return sendNotification(tenantId, clientId, "ORDER_REFUND_DISMISSED", Kind.IMPORTANT,
                Map.of("orderId", orderId, "note", note == null ? "" : note));
    }

    @Override
    public Mono<Void> notifyReceptionToConfirm(String tenantId, UUID clientId, String orderId) {
        return sendNotification(tenantId, clientId, "ORDER_RECEPTION_TO_CONFIRM", Kind.IMPORTANT,
                Map.of("orderId", orderId));
    }

    @Override
    public Mono<Void> notifyFundsReleased(String tenantId, UUID providerId, String orderId, long amountXaf) {
        return sendNotification(tenantId, providerId, "ORDER_FUNDS_RELEASED", Kind.CRITICAL,
                Map.of("orderId", orderId, "amountXaf", String.valueOf(amountXaf)));
    }

    @Override
    public Mono<Void> notifyQuoteExpired(String tenantId, UUID recipientId, String quoteRequestId) {
        return sendNotification(tenantId, recipientId, "QUOTE_EXPIRED", Kind.INFO,
                Map.of("quoteRequestId", quoteRequestId));
    }

    private Mono<Void> sendNotification(String tenantId, UUID recipientId, String templateKey, Kind kind,
                                        Map<String, String> params) {
        // the person's phone and e-mail are not known here (the Kernel gives them only to their owner): inbox, live and push
        return notifier.notifyUser(new UserNotification(tenantId, null, recipientId, INBOX_APPLICATION, templateKey,
                        Map.<String, Object>copyOf(params), kind, Contact.NONE, Map.of("type", templateKey)))
                .doOnError(e -> log.warn("Failed to send notification {} to {}: {}", templateKey, recipientId, e.getMessage()))
                .onErrorResume(e -> Mono.empty())
                .then();
    }
}
