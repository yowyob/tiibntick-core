package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.linkback.application.port.in.ModerateNetworkAlertUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.SweepLinkExpiryUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.NetworkNodeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;

/** An alert nobody closes and a beacon nobody switches off must not stay on the map for ever. */
@Service
@RequiredArgsConstructor
public class LinkExpiryService implements SweepLinkExpiryUseCase {

    private final ModerateNetworkAlertUseCase alerts;
    private final NetworkNodeRepository nodes;
    private final com.yowyob.tiibntick.core.linkback.application.port.in.ManagePoolingUseCase pooling;
    private final com.yowyob.tiibntick.core.linkback.application.port.in.ManageBoardListingsUseCase board;
    private final com.yowyob.tiibntick.core.linkback.application.port.in.CloseDaoProposalUseCase proposals;

    @Override
    public Mono<long[]> sweep(Instant now) {
        return alerts.expireDueAlerts(now)
                .zipWith(nodes.deactivateExpiredBeacons(now).map(Integer::longValue))
                .zipWith(proposals.closeDueProposals(now))
                .zipWith(board.expireDue(now))
                .zipWith(pooling.expireDue(now))
                .map(pair -> new long[] {pair.getT1().getT1().getT1().getT1(), pair.getT1().getT1().getT1().getT2(),
                        pair.getT1().getT1().getT2(), pair.getT1().getT2(), pair.getT2()});
    }
}
