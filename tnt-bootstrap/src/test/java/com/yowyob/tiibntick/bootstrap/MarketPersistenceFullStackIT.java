package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketCampaignRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketListingRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IQuoteRequestRepository;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageQuoteRequestUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketOrderRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMerchantContractRepository;
import com.yowyob.tiibntick.core.marketback.domain.model.*;
import com.yowyob.tiibntick.core.marketback.domain.model.Address;
import com.yowyob.tiibntick.core.marketback.domain.model.DeliveryRequest;
import com.yowyob.tiibntick.core.marketback.domain.model.DeliveryUrgency;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketListingId;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketOrder;
import com.yowyob.tiibntick.core.marketback.domain.model.Money;
import com.yowyob.tiibntick.core.marketback.domain.model.OrderPricing;
import com.yowyob.tiibntick.core.marketback.domain.model.ParcelSpec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.ReactiveTransactionManager;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Market persistence on the real database (audit 2026-12-25): LMA-001 — the second {@code save} of a stored order
 * must not fail on its version; REA-003 — a Market transaction rolls the Market writes back.
 */
@DisplayName("Market — versions des agrégats et transactions du pool Market")
class MarketPersistenceFullStackIT extends MarketPlatformITBase {

    @Autowired IMarketOrderRepository orders;
    @Autowired IMerchantContractRepository contracts;
    @Autowired IMarketCampaignRepository campaigns;
    @Autowired IMarketListingRepository listingRepo;
    @Autowired IQuoteRequestRepository quoteRepo;
    @Autowired IManageQuoteRequestUseCase quoteSweep;
    @Autowired @Qualifier("marketTransactionManager") ReactiveTransactionManager marketTx;
    @Autowired @Qualifier("marketDatabaseClient") DatabaseClient marketDb;

    private MarketOrder order() {
        Address a = new Address("1 rue A", "Bonanjo", "Douala", "CM", null, 4.05, 9.70, null);
        Address b = new Address("2 rue B", "Akwa", "Douala", "CM", null, 4.06, 9.71, null);
        DeliveryRequest dr = new DeliveryRequest(a, b, new ParcelSpec("colis", 1, 10, 10, 10, 0, false, false, false, 1),
                null, null, DeliveryUrgency.STANDARD, null);
        return MarketOrder.create(TENANT.toString(), UUID.randomUUID(), UUID.randomUUID(), MarketListingId.generate(),
                null, dr, OrderPricing.fromEstimate(Money.ofXaf(5000)));
    }

    @Test
    @DisplayName("LMA-001: an order saved, confirmed and saved again is updated each time (no optimistic-lock failure)")
    void successiveSavesOfOneOrderSucceed() {
        MarketOrder order = order();
        orders.save(order).block(WAIT);
        order.confirm();
        MarketOrder second = orders.save(order).block(WAIT);
        assertThat(second.getStatus().name()).isEqualTo("CONFIRMED");

        MarketOrder reloaded = orders.findById(order.getId(), TENANT.toString()).block(WAIT);
        reloaded.cancel("test");
        MarketOrder third = orders.save(reloaded).block(WAIT);
        assertThat(third.getStatus().name()).isEqualTo("CANCELLED");
    }

    @Test
    @DisplayName("REA-003: a failure inside a Market transaction rolls back the Market write")
    void marketTransactionRollsBack() {
        MarketOrder order = order();
        TransactionalOperator tx = TransactionalOperator.create(marketTx);
        assertThatThrownBy(() -> orders.save(order)
                .then(Mono.<Void>error(new IllegalStateException("boom")))
                .as(tx::transactional).block(WAIT)).hasMessageContaining("boom");
        assertThat(orders.findById(order.getId(), TENANT.toString()).block(WAIT))
                .as("the order written inside the failed transaction is gone").isNull();

        MarketOrder kept = order();
        orders.save(kept).as(tx::transactional).block(WAIT);
        assertThat(orders.findById(kept.getId(), TENANT.toString()).block(WAIT)).isNotNull();
    }

    @Test
    @DisplayName("LMA-009: a contract signed by the merchant, reloaded, then counter-signed becomes ACTIVE; a stranger cannot sign")
    void contractSignaturesSurviveAReload() {
        UUID merchant = UUID.randomUUID(), provider = UUID.randomUUID(), listing = UUID.randomUUID();
        db.sql("INSERT INTO tnt_market.market_listings (id, tenant_id, provider_id, provider_type, status, visibility, "
                        + "display_name, contact_email, created_at, updated_at) VALUES (:i, :t, :p, 'RELAY_POINT', 'PUBLISHED', "
                        + "'PUBLIC', 'IT listing', 'it@example.org', now(), now())")
                .bind("i", listing).bind("t", TENANT.toString()).bind("p", provider).fetch().rowsUpdated().block(WAIT);
        MerchantContract c = MerchantContract.negotiate(TENANT.toString(), merchant, provider, MarketListingId.of(listing),
                new ContractTerms(5.0, 100, 1, 30, null, null), java.util.List.of(), java.time.LocalDate.now(),
                java.time.LocalDate.now().plusMonths(6));
        contracts.save(c).block(WAIT);

        MerchantContract afterMerchant = contracts.findById(c.getId()).block(WAIT);
        assertThatThrownBy(() -> afterMerchant.signByMerchant(UUID.randomUUID())).hasMessageContaining("merchant");
        afterMerchant.signByMerchant(merchant);
        contracts.save(afterMerchant).block(WAIT);

        MerchantContract reloaded = contracts.findById(c.getId()).block(WAIT);
        assertThat(reloaded.isMerchantSigned()).isTrue();
        assertThat(reloaded.getStatus()).isEqualTo(ContractStatus.AWAITING_SIGNATURES);
        reloaded.countersignByProvider(provider);
        contracts.save(reloaded).block(WAIT);

        MerchantContract active = contracts.findById(c.getId()).block(WAIT);
        assertThat(active.getStatus()).isEqualTo(ContractStatus.ACTIVE);
        assertThat(active.isProviderSigned()).isTrue();
    }

    @Test
    @DisplayName("LMA-010: a campaign keeps its promo code, administrator and usage counters across reloads")
    void campaignKeepsItsPromoCode() {
        UUID admin = UUID.randomUUID();
        MarketCampaign camp = MarketCampaign.create(TENANT.toString(), admin, "Promo", CampaignType.PROMO_CODE,
                new DiscountRule(DiscountType.PERCENTAGE, 10, 2000, 0), new CampaignScope(true, java.util.List.of(),
                        java.util.List.of(), java.util.List.of()), java.time.LocalDateTime.now().minusDays(1),
                java.time.LocalDateTime.now().plusDays(30), 50, "NOEL-" + admin.toString().substring(0, 6));
        campaigns.save(camp).block(WAIT);

        MarketCampaign loaded = campaigns.findById(camp.getId()).block(WAIT);
        loaded.activate();
        campaigns.save(loaded).block(WAIT);

        MarketCampaign again = campaigns.findById(camp.getId()).block(WAIT);
        assertThat(again.getPromoCode()).isEqualTo(camp.getPromoCode());
        assertThat(again.getMaxUsage()).isEqualTo(50);
        assertThat(again.getAdminId()).isEqualTo(admin);
        assertThat(campaigns.findByPromoCode(camp.getPromoCode(), TENANT.toString()).block(WAIT)).isNotNull();
    }

    private UUID listingAt(UUID provider, String status, Double lat, Double lng) {
        UUID id = UUID.randomUUID();
        var spec = db.sql("INSERT INTO tnt_market.market_listings (id, tenant_id, provider_id, provider_type, status, visibility, "
                        + "display_name, contact_email, coverage_center_lat, coverage_center_lng, created_at, updated_at) "
                        + "VALUES (:i, :t, :p, 'RELAY_POINT', :s, 'PUBLIC', 'IT listing', 'it@example.org', :la, :ln, now(), now())")
                .bind("i", id).bind("t", TENANT.toString()).bind("p", provider).bind("s", status);
        spec = lat == null ? spec.bindNull("la", Double.class) : spec.bind("la", lat);
        spec = lng == null ? spec.bindNull("ln", Double.class) : spec.bind("ln", lng);
        spec.fetch().rowsUpdated().block(WAIT);
        return id;
    }

    @Test
    @DisplayName("LMA-014: the nearby search runs on PostgreSQL, keeps what is within the radius, nearest first, and skips listings with no centre")
    void nearbySearchWorksOnPostgres() {
        // Douala centre (4.0511, 9.7679); about 1 km, about 6 km, about 200 km (Yaoundé), and one with no coverage centre
        UUID near = listingAt(UUID.randomUUID(), "PUBLISHED", 4.0600, 9.7679);
        UUID mid = listingAt(UUID.randomUUID(), "PUBLISHED", 4.1050, 9.7679);
        UUID far = listingAt(UUID.randomUUID(), "PUBLISHED", 3.8480, 11.5021);
        UUID noCentre = listingAt(UUID.randomUUID(), "PUBLISHED", null, null);

        var found = listingRepo.findNearby(4.0511, 9.7679, 10.0, null, TENANT.toString()).collectList().block(WAIT);
        var ids = found.stream().map(l -> l.getId().value()).toList();
        assertThat(ids).contains(near, mid).doesNotContain(far, noCentre);
        assertThat(ids.indexOf(near)).isLessThan(ids.indexOf(mid));

        // the same query with a service type filter (no offers of that type: nothing, but it must run)
        assertThat(listingRepo.findNearby(4.0511, 9.7679, 10.0, ServiceType.HEAVY_CARGO, TENANT.toString())
                .collectList().block(WAIT)).doesNotContain(listingRepo.findById(MarketListingId.of(near), TENANT.toString()).block(WAIT));
    }

    @Test
    @DisplayName("LMA-013: concurrent views are all counted and never overwrite the status of the listing")
    void viewCounterIsAtomic() {
        UUID id = listingAt(UUID.randomUUID(), "PUBLISHED", 4.05, 9.7);
        reactor.core.publisher.Flux.range(0, 20)
                .flatMap(i -> listingRepo.incrementViews(MarketListingId.of(id), TENANT.toString()), 10)
                .collectList().block(WAIT);
        MarketListing reloaded = listingRepo.findById(MarketListingId.of(id), TENANT.toString()).block(WAIT);
        assertThat(reloaded.getViewCount()).isEqualTo(20);
        assertThat(reloaded.getStatus()).isEqualTo(ListingStatus.PUBLISHED);
        assertThat(listingRepo.incrementViews(MarketListingId.generate(), TENANT.toString()).block(WAIT)).isFalse();
    }

    @Test
    @DisplayName("LMA-M-006: a pending quote request past its deadline is expired once and stays expired")
    void overdueQuoteRequestsExpire() {
        UUID provider = UUID.randomUUID();
        UUID listing = listingAt(provider, "PUBLISHED", 4.05, 9.7);
        Address a = new Address("1 rue A", "Bonanjo", "Douala", "CM", null, 4.05, 9.70, null);
        Address b = new Address("2 rue B", "Akwa", "Douala", "CM", null, 4.06, 9.71, null);
        DeliveryRequest dr = new DeliveryRequest(a, b, new ParcelSpec("colis", 1, 10, 10, 10, 0, false, false, false, 1),
                null, null, DeliveryUrgency.STANDARD, null);
        QuoteRequest overdue = QuoteRequest.create(TENANT.toString(), UUID.randomUUID(), MarketListingId.of(listing), provider, dr, -2);
        QuoteRequest fresh = QuoteRequest.create(TENANT.toString(), UUID.randomUUID(), MarketListingId.of(listing), provider, dr, 24);
        quoteRepo.save(overdue).block(WAIT);
        quoteRepo.save(fresh).block(WAIT);

        assertThat(quoteSweep.expireDueQuotes().block(WAIT)).isGreaterThanOrEqualTo(1);

        assertThat(quoteRepo.findById(overdue.getId(), TENANT.toString()).block(WAIT).getStatus()).isEqualTo(QuoteStatus.EXPIRED);
        assertThat(quoteRepo.findById(fresh.getId(), TENANT.toString()).block(WAIT).getStatus()).isEqualTo(QuoteStatus.PENDING);
        quoteSweep.expireDueQuotes().block(WAIT);
        assertThat(quoteRepo.findById(overdue.getId(), TENANT.toString()).block(WAIT).getStatus()).isEqualTo(QuoteStatus.EXPIRED);
    }
}
