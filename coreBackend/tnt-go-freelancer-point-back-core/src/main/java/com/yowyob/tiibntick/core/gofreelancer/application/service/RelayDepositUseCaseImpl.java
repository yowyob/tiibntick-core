package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayDeposit;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.RelayDepositUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Thin delegate over {@link RelayDepositService} (product mirror of hub deposits).
 *
 * @author MANFOUO BRAUN
 * @deprecated Prefer inventory + delivery-core orchestration; kept for REST compatibility.
 */
@Deprecated
@Service
@RequiredArgsConstructor
public class RelayDepositUseCaseImpl implements RelayDepositUseCase {

    private final RelayDepositService relayDepositService;

    @Override
    public Mono<RelayDeposit> createRelayDeposit(UUID packetId, UUID clientId, UUID relayPointId, Double storageFee) {
        return relayDepositService.createRelayDeposit(packetId, clientId, relayPointId, storageFee);
    }

    @Override public Flux<RelayDeposit> getDepositsByRelayPointId(UUID id) { return relayDepositService.getDepositsByRelayPointId(id); }
    @Override public Mono<RelayDeposit> findById(UUID id) { return relayDepositService.findById(id); }
    @Override public Flux<RelayDeposit> getDepositsByClientId(UUID id) { return relayDepositService.getDepositsByClientId(id); }
    @Override public Flux<com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayDepositStorage> getStorageViewsByRelayPointId(UUID id) { return relayDepositService.getStorageViewsByRelayPointId(id); }
    @Override public Mono<RelayDeposit> markAsRetrieved(UUID id, String otpCode) { return relayDepositService.markAsRetrieved(id, otpCode); }

    @Override
    public Mono<RelayDeposit> markAsRetrieved(UUID id, String otpCode, String overrideReason, UUID actor) {
        return relayDepositService.markAsRetrieved(id, otpCode, overrideReason, actor);
    }
}
