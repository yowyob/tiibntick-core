package com.yowyob.tiibntick.core.marketback.adapter.out.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

/**
 * Matrix line « Market » (LA-2): the eight market events reach the right person through the REAL notification engine,
 * kept in the inbox (they used to go to the live WebSocket channel only and were lost when nobody was connected), with
 * the kind that fits what the person must do.
 */
@DisplayName("Market notifications through the real notification engine")
class MarketNotificationAdapterTest {

    private final EngineKit kit = new EngineKit();
    private final MarketNotificationAdapter adapter = new MarketNotificationAdapter(kit.engine);
    private final UUID client = UUID.randomUUID();
    private final UUID provider = UUID.randomUUID();

    @Test
    @DisplayName("a quote received, a request, a confirmation, a listing decision: IMPORTANT (inbox, live, push when away)")
    void actionsAreImportant() {
        adapter.notifyClientQuoteReceived("t1", client, "Q-1", "Awa Transport").block();
        adapter.notifyProviderNewQuoteRequest("t1", provider, "Q-1", "Douala").block();
        adapter.notifyOrderConfirmed("t1", client, "O-1", "Awa Transport").block();
        adapter.notifyListingApproved("t1", provider, "L-1").block();
        adapter.notifyListingRejected("t1", provider, "L-2", "Photos manquantes").block();

        assertThat(kit.notifier.sent).extracting(s -> s.notification().templateKey()).containsExactly(
                "CLIENT_QUOTE_RECEIVED", "PROVIDER_NEW_QUOTE_REQUEST", "ORDER_CONFIRMED", "LISTING_APPROVED", "LISTING_REJECTED");
        assertThat(kit.notifier.sent).allSatisfy(s -> {
            assertThat(s.notification().kind()).isEqualTo(Kind.IMPORTANT);
            assertThat(s.channels()).containsExactly("IN_APP", "WEBSOCKET", "PUSH");
            assertThat(s.notification().tenantId()).isEqualTo("t1");
            assertThat(s.notification().application()).isEqualTo("tiibntick-market");
            assertThat(s.notification().metadata()).containsEntry("type", s.notification().templateKey());
        });
        assertThat(kit.to(client)).extracting(s -> s.notification().templateKey())
                .containsExactly("CLIENT_QUOTE_RECEIVED", "ORDER_CONFIRMED");
        assertThat(kit.to(provider)).hasSize(3);
        assertThat(kit.notifier.sent.get(0).notification().params())
                .containsEntry("quoteRequestId", "Q-1").containsEntry("providerName", "Awa Transport");
        assertThat(kit.notifier.sent.get(4).notification().params()).containsEntry("reason", "Photos manquantes");
    }

    @Test
    @DisplayName("a payment received by the provider is money: CRITICAL, with the amount")
    void paymentIsCritical() {
        adapter.notifyOrderPaid("t1", provider, "O-1", 25000L).block();

        assertThat(kit.notifier.only().notification().kind()).isEqualTo(Kind.CRITICAL);
        assertThat(kit.notifier.only().notification().templateKey()).isEqualTo("ORDER_PAID");
        assertThat(kit.notifier.only().notification().params()).containsEntry("amountXaf", "25000");
        // no address is known for a market provider: the paying channels (e-mail, WhatsApp, SMS) are not attempted
        assertThat(kit.notifier.only().channels()).containsExactly("IN_APP", "WEBSOCKET", "PUSH");
    }

    @Test
    @DisplayName("a completed order and a published review are information: inbox and live only")
    void informationIsInfo() {
        adapter.notifyOrderCompleted("t1", client, "O-1").block();
        adapter.notifyReviewPublished("t1", provider, "R-1", 4.5).block();

        assertThat(kit.notifier.sent).allSatisfy(s -> {
            assertThat(s.notification().kind()).isEqualTo(Kind.INFO);
            assertThat(s.channels()).containsExactly("IN_APP", "WEBSOCKET");
        });
        assertThat(kit.notifier.sent.get(1).notification().params()).containsEntry("rating", "4.5");
    }

    @Test
    @DisplayName("refund, reception and quote expiry (D-372, D-383): money is CRITICAL, what asks for action IMPORTANT")
    void refundReceptionAndExpiry() {
        adapter.notifyRefundRequested("t1", provider, "O-1", "Changed my mind").block();
        adapter.notifyRefundRefused("t1", client, "O-1", "Already dispatched").block();
        adapter.notifyRefundDismissed("t1", client, "O-1", "Not justified").block();
        adapter.notifyReceptionToConfirm("t1", client, "O-1").block();
        adapter.notifyOrderRefunded("t1", client, "O-1", 12000L).block();
        adapter.notifyFundsReleased("t1", provider, "O-1", 9000L).block();
        adapter.notifyQuoteExpired("t1", client, "Q-1").block();

        assertThat(kit.notifier.sent).extracting(s -> s.notification().templateKey()).containsExactly(
                "ORDER_REFUND_REQUESTED", "ORDER_REFUND_REFUSED", "ORDER_REFUND_DISMISSED", "ORDER_RECEPTION_TO_CONFIRM",
                "ORDER_REFUNDED", "ORDER_FUNDS_RELEASED", "QUOTE_EXPIRED");
        assertThat(kit.notifier.sent).extracting(s -> s.notification().kind()).containsExactly(
                Kind.IMPORTANT, Kind.IMPORTANT, Kind.IMPORTANT, Kind.IMPORTANT, Kind.CRITICAL, Kind.CRITICAL, Kind.INFO);
        assertThat(kit.notifier.sent.get(4).notification().params()).containsEntry("amountXaf", "12000");
        assertThat(kit.notifier.sent.get(5).notification().params()).containsEntry("amountXaf", "9000");
        assertThat(kit.to(provider)).extracting(s -> s.notification().templateKey())
                .containsExactly("ORDER_REFUND_REQUESTED", "ORDER_FUNDS_RELEASED");
    }

    @Test
    @DisplayName("a failing sending system never fails the market use case")
    void neverFailsTheCaller() {
        MarketNotificationAdapter broken = new MarketNotificationAdapter(new INotifyUserUseCase() {
            @Override public Mono<List<String>> notifyAddress(AddressNotification n) {
                return Mono.error(new IllegalStateException("down"));
            }
            @Override public Mono<List<String>> notifyUser(UserNotification n) {
                return Mono.error(new IllegalStateException("down"));
            }
        });
        broken.notifyOrderPaid("t1", provider, "O-1", 100L).block();
        assertThat(kit.notifier.sent).isEmpty();
    }
}
