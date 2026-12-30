package com.yowyob.tiibntick.core.marketback.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.auth.application.port.out.IMarketRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.model.MarketRules;
import com.yowyob.tiibntick.core.billing.pricing.domain.port.in.IPricingUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketEventPublisher;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketNotificationPort;
import com.yowyob.tiibntick.core.marketback.application.port.out.IQuoteRequestRepository;
import com.yowyob.tiibntick.core.marketback.application.security.MarketOwnership;
import com.yowyob.tiibntick.core.marketback.domain.model.Address;
import com.yowyob.tiibntick.core.marketback.domain.model.DeliveryRequest;
import com.yowyob.tiibntick.core.marketback.domain.model.DeliveryUrgency;
import com.yowyob.tiibntick.core.marketback.domain.model.MarketListingId;
import com.yowyob.tiibntick.core.marketback.domain.model.ParcelSpec;
import com.yowyob.tiibntick.core.marketback.domain.model.QuoteRequest;
import com.yowyob.tiibntick.core.marketback.domain.model.QuoteStatus;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@DisplayName("Quote request expiry (D-383)")
class QuoteExpiryTest {

    private final IQuoteRequestRepository quotes = mock(IQuoteRequestRepository.class);
    private final IMarketNotificationPort notifications = mock(IMarketNotificationPort.class);
    @SuppressWarnings("unchecked")
    private final ObjectProvider<IMarketRulesPolicy> rules = mock(ObjectProvider.class);
    private final MarketOwnership ownership = mock(MarketOwnership.class);
    private final IMarketEventPublisher events = mock(IMarketEventPublisher.class);
    private final QuoteRequestApplicationService service = new QuoteRequestApplicationService(
            ownership, quotes, events, notifications, mock(IPricingUseCase.class), rules);

    private QuoteRequest quote(UUID provider) {
        Address a = new Address("Rue 1", "Bonanjo", "Douala", "CM", null, null, null, null);
        return QuoteRequest.create("t1", UUID.randomUUID(), MarketListingId.generate(), provider,
                new DeliveryRequest(a, a, new ParcelSpec("colis", 1, 1, 1, 1, 0, false, false, false, 1), null, null,
                        DeliveryUrgency.STANDARD, null), 24);
    }

    @Test
    @DisplayName("the quotes past their date are expired, saved, and their client and provider notified")
    void expiresAndNotifies() {
        UUID provider = UUID.randomUUID();
        QuoteRequest withProvider = quote(provider);
        QuoteRequest open = quote(null);
        when(quotes.findPendingExpired()).thenReturn(Flux.just(withProvider, open));
        when(quotes.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(notifications.notifyQuoteExpired(any(), any(), any())).thenReturn(Mono.empty());

        assertThat(service.expireDueQuotes().block()).isEqualTo(2);
        assertThat(withProvider.getStatus()).isEqualTo(QuoteStatus.EXPIRED);
        assertThat(open.getStatus()).isEqualTo(QuoteStatus.EXPIRED);
        verify(notifications).notifyQuoteExpired(eq("t1"), eq(withProvider.getClientId()), any());
        verify(notifications).notifyQuoteExpired(eq("t1"), eq(provider), any());
        verify(notifications).notifyQuoteExpired(eq("t1"), eq(open.getClientId()), any());
        verify(notifications, never()).notifyQuoteExpired(eq("t1"), eq((UUID) null), any());
    }

    @Test
    @DisplayName("a quote that fails to expire does not stop the others")
    void oneFailureDoesNotBlockTheRest() {
        QuoteRequest bad = quote(null);
        QuoteRequest good = quote(null);
        when(quotes.findPendingExpired()).thenReturn(Flux.just(bad, good));
        when(quotes.save(bad)).thenReturn(Mono.error(new IllegalStateException("db")));
        when(quotes.save(good)).thenReturn(Mono.just(good));
        when(notifications.notifyQuoteExpired(any(), any(), any())).thenReturn(Mono.empty());

        assertThat(service.expireDueQuotes().block()).isEqualTo(1);
        assertThat(good.getStatus()).isEqualTo(QuoteStatus.EXPIRED);
    }

    @Test
    @DisplayName("a new quote request lives the days chosen by the administrator (7 by default)")
    void lifetimeFollowsTheRules() {
        IMarketRulesPolicy policy = mock(IMarketRulesPolicy.class);
        when(rules.getIfAvailable()).thenReturn(policy);
        when(policy.rulesOf(any())).thenReturn(Mono.just(new MarketRules(new BigDecimal("0.10"), 3)));
        var cmd = new com.yowyob.tiibntick.core.marketback.application.port.in.command.CreateQuoteRequestCommand(
                "11111111-1111-1111-1111-111111111111", UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "Rue", "Bonanjo", "Douala", null, null, "Rue", "Akwa", "Douala", null, null,
                "colis", 1, 1, 1, 1, 0, false, false, false, 1, null, null, DeliveryUrgency.STANDARD, null, null);
        when(quotes.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(notifications.notifyProviderNewQuoteRequest(any(), any(), any(), any())).thenReturn(Mono.empty());
        when(events.publishAll(any(), any())).thenReturn(Mono.empty());
        when(ownership.recordOwner(any(), any(), any())).thenReturn(Mono.empty());

        org.mockito.ArgumentCaptor<QuoteRequest> saved = org.mockito.ArgumentCaptor.forClass(QuoteRequest.class);
        service.createQuoteRequest(cmd).block();
        verify(quotes).save(saved.capture());
        assertThat(Duration.between(saved.getValue().getCreatedAt(), saved.getValue().getExpiresAt()))
                .isEqualTo(Duration.ofDays(3));
    }
}
