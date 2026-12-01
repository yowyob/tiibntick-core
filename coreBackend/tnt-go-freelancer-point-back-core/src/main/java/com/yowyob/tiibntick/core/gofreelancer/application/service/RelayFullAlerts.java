package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayDeposit;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.deliveryNeed.DeliveryNeedStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * Lot C-59 — after a parcel is deposited, checks whether the relay point is now full and, if so,
 * tells the relay owner and the senders still heading there. Lot C-59s: "full" is read from the
 * core hub (D-185), so a relay without a declared capacity fills up too (default hub capacity).
 *
 * <p>No place is reserved when a sender chooses a relay point: a relay can fill up between that
 * choice and the deposit, which is exactly what this alert reports. Best-effort: never fails the
 * deposit.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RelayFullAlerts {

    private final RelayPointDirectoryService directory;
    private final InAppEvents events;

    public Mono<Void> afterDeposit(GofpRelayPoint rp, RelayDeposit deposit) {
        if (rp == null) {
            return Mono.empty();
        }
        return directory.withOccupancy(rp)
                .filter(RelayPointDirectoryService::isFull)
                .flatMap(full -> events.relayFull(full,
                        directory.notYetDeposited(full)
                                .filter(n -> n.getStatus() != DeliveryNeedStatus.COMPLETED),
                        deposit.getId(), deposit.getPacketId()))
                .onErrorResume(e -> {
                    log.warn("Relay-full check failed for relay point {}: {}", rp.getId(), e.getMessage());
                    return Mono.empty();
                });
    }
}
