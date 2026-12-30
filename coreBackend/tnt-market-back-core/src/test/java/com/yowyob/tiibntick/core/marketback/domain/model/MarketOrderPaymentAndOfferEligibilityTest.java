package com.yowyob.tiibntick.core.marketback.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.yowyob.tiibntick.core.marketback.domain.exception.MarketDomainException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** LMA-004 (declared payment checked against the order total), LMA-007 (offer eligibility), LMA-M-006 (quote expiry). */
class MarketOrderPaymentAndOfferEligibilityTest {

    private static final String TENANT = UUID.randomUUID().toString();

    private static DeliveryRequest request(Double lat1, Double lng1, Double lat2, Double lng2, double weight) {
        Address a = new Address("1 rue A", "Bonanjo", "Douala", "CM", null, lat1, lng1, null);
        Address b = new Address("2 rue B", "Akwa", "Douala", "CM", null, lat2, lng2, null);
        return new DeliveryRequest(a, b, new ParcelSpec("colis", weight, 10, 10, 10, 0, false, false, false, 1),
                null, null, DeliveryUrgency.STANDARD, null);
    }

    private static MarketOrder confirmedOrder(long total) {
        MarketOrder order = MarketOrder.create(TENANT, UUID.randomUUID(), UUID.randomUUID(), MarketListingId.generate(), null,
                request(4.05, 9.70, 4.06, 9.71, 1), OrderPricing.fromEstimate(Money.ofXaf(total)));
        order.confirm();
        return order;
    }

    private static PaymentInfo paid(long amount, String currency) {
        return new PaymentInfo(PaymentMethod.WALLET, "TX-1", LocalDateTime.now(), new Money(amount, currency), null);
    }

    @Test
    @DisplayName("an order paid 1 XAF for a 5000 XAF total is refused and stays CONFIRMED")
    void underpaymentIsRefused() {
        MarketOrder order = confirmedOrder(5000);
        assertThatThrownBy(() -> order.markAsPaid(paid(1, "XAF")))
                .isInstanceOf(MarketDomainException.class).hasMessageContaining("lower than the order total");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    @DisplayName("a payment in another currency, or without an amount, is refused")
    void currencyAndMissingAmountAreRefused() {
        MarketOrder order = confirmedOrder(5000);
        assertThatThrownBy(() -> order.markAsPaid(paid(5000, "EUR"))).isInstanceOf(MarketDomainException.class);
        assertThatThrownBy(() -> order.markAsPaid(new PaymentInfo(PaymentMethod.WALLET, "TX", LocalDateTime.now(), null, null)))
                .isInstanceOf(MarketDomainException.class);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    @DisplayName("paying the total, or more, makes the order PAID")
    void fullPaymentIsAccepted() {
        MarketOrder exact = confirmedOrder(5000);
        exact.markAsPaid(paid(5000, "XAF"));
        assertThat(exact.getStatus()).isEqualTo(OrderStatus.PAID);
        MarketOrder more = confirmedOrder(5000);
        more.markAsPaid(paid(5500, "xaf"));
        assertThat(more.getStatus()).isEqualTo(OrderStatus.PAID);
    }

    private static ServiceOffer offer(long perKm, double maxDistanceKm, boolean active) {
        ServiceOffer o = ServiceOffer.create(TENANT, MarketListingId.generate(), UUID.randomUUID(), "Livraison",
                ServiceType.STANDARD_DELIVERY,
                new PricingRules(Money.ofXaf(1000), Money.ofXaf(perKm), Money.ofXaf(0), Money.ofXaf(1000), null, "XAF", null),
                new ServiceConstraints(50, 100, 100, 100, 1_000_000, true, true, false, false, maxDistanceKm),
                new OfferAvailability(Set.of(java.time.DayOfWeek.values()), null, null, List.of(), true, true));
        if (active) {
            o.activate();
        }
        return o;
    }

    @Test
    @DisplayName("an archived or inactive offer cannot take an order")
    void inactiveOfferIsRefused() {
        ServiceOffer draft = offer(100, 0, false);
        assertThat(draft.unavailabilityReason(request(4.05, 9.70, 4.06, 9.71, 1))).contains("not active");
    }

    @Test
    @DisplayName("an offer priced by distance refuses an order whose coordinates are missing (it would cost the minimum)")
    void missingCoordinatesAreRefusedWhenDistanceMatters() {
        ServiceOffer perKm = offer(100, 0, true);
        assertThat(perKm.unavailabilityReason(request(null, null, null, null, 1))).contains("coordinates");
        ServiceOffer bounded = offer(0, 20, true);
        assertThat(bounded.unavailabilityReason(request(4.05, 9.70, null, null, 1))).contains("coordinates");
    }

    @Test
    @DisplayName("an offer that does not depend on distance still takes an order without coordinates")
    void flatOfferNeedsNoCoordinates() {
        ServiceOffer flat = offer(0, 0, true);
        assertThat(flat.unavailabilityReason(request(null, null, null, null, 1))).isNull();
    }

    @Test
    @DisplayName("a parcel over the weight limit, or a trip over the distance limit, is refused")
    void constraintsAreApplied() {
        ServiceOffer o = offer(100, 5, true);
        assertThat(o.unavailabilityReason(request(4.05, 9.70, 4.06, 9.71, 80))).contains("cannot handle");
        assertThat(o.unavailabilityReason(request(4.05, 9.70, 4.60, 9.71, 1))).contains("cannot handle"); // ~60 km
        assertThat(o.unavailabilityReason(request(4.05, 9.70, 4.06, 9.71, 1))).isNull();
    }

    @Test
    @DisplayName("only a pending or answered quote request expires; expiring twice or after a cancellation changes nothing")
    void quoteExpiryOnlyClosesPendingRequests() {
        QuoteRequest pending = QuoteRequest.create(TENANT, UUID.randomUUID(), MarketListingId.generate(), UUID.randomUUID(),
                request(4.05, 9.70, 4.06, 9.71, 1), 24);
        pending.expire();
        assertThat(pending.getStatus()).isEqualTo(QuoteStatus.EXPIRED);
        pending.expire();
        assertThat(pending.getStatus()).isEqualTo(QuoteStatus.EXPIRED);

        QuoteRequest cancelled = QuoteRequest.create(TENANT, UUID.randomUUID(), MarketListingId.generate(), UUID.randomUUID(),
                request(4.05, 9.70, 4.06, 9.71, 1), 24);
        cancelled.cancel("no longer needed");
        cancelled.expire();
        assertThat(cancelled.getStatus()).isEqualTo(QuoteStatus.CANCELLED);
    }
}
