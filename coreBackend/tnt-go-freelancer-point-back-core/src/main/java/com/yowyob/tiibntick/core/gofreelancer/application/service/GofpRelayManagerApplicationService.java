package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.actor.application.port.out.IRelayOperatorRepository;
import com.yowyob.tiibntick.core.actor.domain.model.RelayOperatorProfile;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.RelayManagerResponse;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.GofpRelayManagerUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * Lists relay point managers (RELAY_OPERATOR actors in {@code tnt-actor-core})
 * for the admin dashboard, enriched with the owner contact fields already
 * denormalised on {@link GofpRelayPoint} — a {@link RelayOperatorProfile} has
 * only {@code actorId}/{@code hubId}, no name/phone/email of its own.
 *
 * @author MANFOUO BRAUN
 */
@Service
@RequiredArgsConstructor
public class GofpRelayManagerApplicationService implements GofpRelayManagerUseCase {

    private static final UUID DEFAULT_TENANT = TenantContextHolder.SYSTEM_TENANT;

    private final IRelayOperatorRepository relayOperatorRepository;
    private final GofpRelayPointRepository gofpRelayPointRepository;

    @Override
    public Flux<RelayManagerResponse> listRelayManagers() {
        return relayOperatorRepository.findByTenantId(DEFAULT_TENANT)
                .flatMap(this::toResponse);
    }

    private Mono<RelayManagerResponse> toResponse(RelayOperatorProfile profile) {
        return gofpRelayPointRepository.findByCoreRelayPointId(profile.hubId())
                .map(rp -> new RelayManagerResponse(
                        profile.actorId(),
                        rp.getOwnerFirstName(),
                        rp.getOwnerLastName(),
                        rp.getOwnerPhone(),
                        rp.getOwnerEmail(),
                        null,
                        null,
                        List.of(rp.getId())))
                .defaultIfEmpty(new RelayManagerResponse(
                        profile.actorId(), null, null, null, null, null, null, List.of()));
    }
}
