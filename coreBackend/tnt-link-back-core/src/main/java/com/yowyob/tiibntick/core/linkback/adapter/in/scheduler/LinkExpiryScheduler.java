package com.yowyob.tiibntick.core.linkback.adapter.in.scheduler;

import com.yowyob.tiibntick.core.linkback.application.port.in.SweepLinkExpiryUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

/** Runs the expiry sweep every few minutes. Idempotent, so several instances running it at once is harmless. */
@Slf4j
@Component
@RequiredArgsConstructor
public class LinkExpiryScheduler {

    private final SweepLinkExpiryUseCase sweepUseCase;

    @Scheduled(initialDelayString = "${tnt.link-back.expiry.initial-delay-ms:60000}",
            fixedDelayString = "${tnt.link-back.expiry.sweep-ms:300000}")
    public void sweep() {
        sweepUseCase.sweep(Instant.now())
                .doOnNext(counts -> {
                    if (counts[0] > 0 || counts[1] > 0 || counts[2] > 0 || counts[3] > 0 || counts[4] > 0) {
                        log.info("Link expiry sweep: {} alerts expired, {} beacons switched off, {} votes closed, {} board entries expired, {} pooling suggestions expired",
                                counts[0], counts[1], counts[2], counts[3], counts[4]);
                    }
                })
                .onErrorResume(ex -> {
                    log.warn("Link expiry sweep failed, will retry at the next run: {}", ex.getMessage());
                    return reactor.core.publisher.Mono.empty();
                })
                .subscribe();
    }
}
