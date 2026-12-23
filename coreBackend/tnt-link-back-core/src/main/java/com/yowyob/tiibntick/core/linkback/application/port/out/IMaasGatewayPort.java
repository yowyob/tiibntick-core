package com.yowyob.tiibntick.core.linkback.application.port.out;

import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasCall;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasReply;
import reactor.core.publisher.Mono;

/**
 * Generic outbound port to Yowyob Location &amp; Maps (D-236): any operation of the catalogue, made with the Kernel
 * token of the user being served (401, and no call, without one). MAAS answers that are not successes become
 * exceptions with the MAAS meaning kept.
 */
public interface IMaasGatewayPort {

    Mono<MaasReply> exchange(MaasCall call);
}
