package com.yowyob.tiibntick.core.gofreelancer.application.port.in;

import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.RelayManagerResponse;
import reactor.core.publisher.Flux;

public interface GofpRelayManagerUseCase {

    /** All relay point managers (RELAY_OPERATOR actors) for the system tenant. */
    Flux<RelayManagerResponse> listRelayManagers();
}
