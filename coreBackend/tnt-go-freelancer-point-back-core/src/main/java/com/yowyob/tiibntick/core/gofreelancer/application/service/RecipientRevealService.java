package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;

/**
 * Discreet surprises (D-314): when the reveal date chosen by the sender has come, the recipient is told once, with the
 * gift message. Run by {@code RecipientRevealScheduler}; each need is handled alone so one failure stops nothing.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecipientRevealService {

    static final int BATCH = 100;

    private final IDeliveryNeedRepository needs;
    private final DeliveryRepository deliveries;
    private final RecipientNotificationService notifications;

    /** @return how many recipients were handled */
    public Mono<Long> revealDue(Instant now) {
        return needs.findRevealDue(now, BATCH).concatMap(need -> deliveries.findByDeliveryNeedId(need.getId())
                        .map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty())
                        .flatMap(opt -> notifications.onReveal(TenantContextHolder.marketTenant(), need,
                                opt.map(d -> d.getTrackingCode()).orElse(null),
                                opt.map(HandoverCodeService::deliveryStillOpen).orElse(true)))
                        .thenReturn(1L)
                        .onErrorResume(e -> {
                            log.warn("RECIPIENT_REVEAL_FAILED need={}: {}", need.getId(), e.toString());
                            return Mono.just(0L);
                        }))
                .reduce(0L, Long::sum);
    }
}
