package com.yowyob.tiibntick.core.marketback.adapter.in.scheduler;

import com.yowyob.tiibntick.core.marketback.application.port.in.IManageQuoteRequestUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Expires the quote requests past their date (D-383, LMA-M-006): hourly by default
 * ({@code tnt.market.quote-expiry.cron}), one instance at a time (ShedLock). A quote request unanswered or answered but
 * not selected a number of days after its creation (7 by default, adjustable) is expired and its client and provider
 * notified.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class QuoteExpiryScheduler {

    private final IManageQuoteRequestUseCase quotes;

    @Scheduled(cron = "${tnt.market.quote-expiry.cron:0 0 * * * *}")
    @SchedulerLock(name = "market-quote-expiry", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void run() {
        quotes.expireDueQuotes().subscribe(
                expired -> {
                    if (expired > 0) {
                        log.info("Market quote expiry: {} quote request(s) expired", expired);
                    }
                },
                e -> log.error("Market quote expiry failed", e));
    }
}
