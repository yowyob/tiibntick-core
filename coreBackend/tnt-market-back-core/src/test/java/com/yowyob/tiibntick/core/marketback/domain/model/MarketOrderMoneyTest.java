package com.yowyob.tiibntick.core.marketback.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.yowyob.tiibntick.core.marketback.domain.event.MarketOrderCompletedEvent;
import com.yowyob.tiibntick.core.marketback.domain.event.MarketOrderRefundedEvent;
import com.yowyob.tiibntick.core.marketback.domain.exception.MarketDomainException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Market order — promo, escrow, reception and refund states (D-372, D-383, D-360)")
class MarketOrderMoneyTest {

    private static MarketOrder order(long price) {
        Address a = new Address("Rue 1", "Bonanjo", "Douala", "CM", null, null, null, null);
        DeliveryRequest request = new DeliveryRequest(a, a,
                new ParcelSpec("colis", 2, 10, 10, 10, 1000, false, false, false, 1), null, null,
                DeliveryUrgency.STANDARD, null);
        return MarketOrder.create("t1", UUID.randomUUID(), UUID.randomUUID(), MarketListingId.generate(),
                ServiceOfferId.generate(), request, OrderPricing.fromEstimate(Money.ofXaf(price)));
    }

    private static MarketOrder paid(long price) {
        MarketOrder o = order(price);
        o.confirm();
        o.escrowIntentPrepared(UUID.randomUUID(), new BigDecimal("0.10"), price / 10, price - price / 10);
        o.markEscrowHeld(new PaymentInfo(PaymentMethod.WALLET, "esc-1", LocalDateTime.now(), Money.ofXaf(price), null));
        return o;
    }

    @Test
    @DisplayName("a promo discount is capped so that at least one unit is left, and the list price is kept for the commission")
    void promoDiscountIsCapped() {
        MarketOrder o = order(5000);
        o.applyCampaignDiscount(UUID.randomUUID(), "PROMO", DiscountFunding.PROVIDER, Money.ofXaf(9000));
        assertThat(o.getPricing().total().amount()).isEqualTo(1);
        assertThat(o.getPricing().discount().amount()).isEqualTo(4999);
        assertThat(o.listPrice().amount()).isEqualTo(5000);
        assertThat(o.getDiscountFundedBy()).isEqualTo(DiscountFunding.PROVIDER);
        assertThat(o.getPromoCode()).isEqualTo("PROMO");
    }

    @Test
    @DisplayName("a promo code only applies to an order that is not confirmed yet")
    void promoOnlyOnDraft() {
        MarketOrder o = order(5000);
        o.confirm();
        assertThatThrownBy(() -> o.applyCampaignDiscount(UUID.randomUUID(), "PROMO", DiscountFunding.PLATFORM, Money.ofXaf(100)))
                .isInstanceOf(MarketDomainException.class);
    }

    @Test
    @DisplayName("the escrow is held on a CONFIRMED order only, after its intent was prepared; the order becomes PAID")
    void escrowHeld() {
        MarketOrder o = order(10000);
        assertThatThrownBy(() -> o.escrowIntentPrepared(UUID.randomUUID(), BigDecimal.TEN, 1, 1))
                .isInstanceOf(MarketDomainException.class);
        o.confirm();
        assertThatThrownBy(() -> o.markEscrowHeld(new PaymentInfo(PaymentMethod.WALLET, "x", LocalDateTime.now(),
                Money.ofXaf(10000), null))).isInstanceOf(MarketDomainException.class);
        MarketOrder p = paid(10000);
        assertThat(p.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(p.isEscrowOpen()).isTrue();
        assertThat(p.getCommissionAmount()).isEqualTo(1000);
        assertThat(p.getProviderAmount()).isEqualTo(9000);
    }

    @Test
    @DisplayName("the reception is confirmed on a DELIVERED order: COMPLETED, photo kept, event published")
    void receptionConfirmation() {
        MarketOrder o = paid(10000);
        o.dispatch(UUID.randomUUID());
        o.markInTransit();
        assertThatThrownBy(() -> o.confirmReception("photo")).isInstanceOf(MarketDomainException.class);
        o.markDelivered();
        o.pullDomainEvents();
        o.confirmReception("  https://media/p.jpg ");
        assertThat(o.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(o.getReceptionPhotoRef()).isEqualTo("https://media/p.jpg");
        assertThat(o.getReceptionConfirmedAt()).isNotNull();
        assertThat(o.pullDomainEvents()).hasAtLeastOneElementOfType(MarketOrderCompletedEvent.class);
        o.markFundsReleased();
        assertThat(o.isEscrowOpen()).isFalse();
    }

    @Test
    @DisplayName("a refund is asked after the payment and before the delivery only, with a reason")
    void refundWindow() {
        MarketOrder draft = order(1000);
        assertThatThrownBy(() -> draft.requestRefund("why")).isInstanceOf(MarketDomainException.class);
        MarketOrder o = paid(10000);
        assertThatThrownBy(() -> o.requestRefund(" ")).isInstanceOf(MarketDomainException.class);
        o.dispatch(UUID.randomUUID());
        o.requestRefund("too slow");
        assertThat(o.getStatus()).isEqualTo(OrderStatus.REFUND_REQUESTED);
        assertThat(o.getRefundPreviousStatus()).isEqualTo(OrderStatus.DISPATCHED);

        MarketOrder delivered = paid(10000);
        delivered.dispatch(UUID.randomUUID());
        delivered.markInTransit();
        delivered.markDelivered();
        assertThatThrownBy(() -> delivered.requestRefund("late")).isInstanceOf(MarketDomainException.class);
    }

    @Test
    @DisplayName("accepted: REFUNDED with the decision and an event; the status never goes on after")
    void refundAccepted() {
        MarketOrder o = paid(10000);
        o.requestRefund("changed my mind");
        o.pullDomainEvents();
        o.markRefunded("PROVIDER_ACCEPTED", "ok");
        assertThat(o.getStatus()).isEqualTo(OrderStatus.REFUNDED);
        assertThat(o.getRefundDecision()).isEqualTo("PROVIDER_ACCEPTED");
        assertThat(o.getRefundedAt()).isNotNull();
        assertThat(o.isEscrowOpen()).isFalse();
        assertThat(o.pullDomainEvents()).hasAtLeastOneElementOfType(MarketOrderRefundedEvent.class);
        assertThatThrownBy(() -> o.markRefunded("ADMIN_GRANTED", "x")).isInstanceOf(MarketDomainException.class);
    }

    @Test
    @DisplayName("refused then denied by the administrator: the order goes back to the status it had, and further delivery steps are kept")
    void refundDenied() {
        MarketOrder o = paid(10000);
        o.dispatch(UUID.randomUUID());
        o.requestRefund("slow");
        UUID dispute = UUID.randomUUID();
        o.refuseRefund("already moving", dispute);
        assertThat(o.getRefundDecision()).isEqualTo("PROVIDER_REFUSED");
        assertThat(o.getDisputeId()).isEqualTo(dispute);
        assertThatThrownBy(() -> o.refuseRefund("again", dispute)).isInstanceOf(MarketDomainException.class);
        o.deliveryProgressedDuringRefund(OrderStatus.IN_TRANSIT);
        o.deliveryProgressedDuringRefund(OrderStatus.DISPATCHED); // an older event never moves it back
        o.denyRefund("ADMIN_DENIED", "not justified");
        assertThat(o.getStatus()).isEqualTo(OrderStatus.IN_TRANSIT);
        assertThat(o.getRefundDecision()).isEqualTo("ADMIN_DENIED");
        assertThat(o.isEscrowOpen()).isTrue();
    }

    @Test
    @DisplayName("an order under refund or already refunded cannot be cancelled again")
    void noCancelWhileRefunding() {
        MarketOrder o = paid(10000);
        o.requestRefund("slow");
        assertThatThrownBy(() -> o.cancel("x")).isInstanceOf(MarketDomainException.class);
    }

    @Test
    @DisplayName("a cancelled paid order whose price was returned keeps CANCELLED and is marked refunded")
    void cancelledThenRefunded() {
        MarketOrder o = paid(10000);
        o.cancel("provider cannot deliver");
        o.markRefunded("CANCELLED_BY_PROVIDER", "provider cannot deliver");
        assertThat(o.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(o.getRefundedAt()).isNotNull();
        assertThat(o.isEscrowOpen()).isFalse();
    }

    @Test
    @DisplayName("the money state survives persistence: extras() then withExtras() give the same order state")
    void extrasRoundTrip() {
        MarketOrder o = paid(10000);
        o.requestRefund("slow");
        MarketOrder copy = order(10000).withExtras(o.extras());
        assertThat(copy.extras()).isEqualTo(o.extras());
        assertThat(copy.getRefundPreviousStatus()).isEqualTo(OrderStatus.PAID);
    }
}
