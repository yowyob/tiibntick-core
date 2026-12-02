package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.RelayManagerResponse;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.GofpRelayManagerUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * Admin listing of relay point managers. See
 * {@link com.yowyob.tiibntick.core.gofreelancer.application.service.GofpRelayManagerApplicationService}.
 *
 * @author MANFOUO BRAUN
 */
@RestController
@RequestMapping("/api/v1/gofp/relay-managers")
@RequiredArgsConstructor
public class GofpRelayManagerController {

    private final GofpRelayManagerUseCase relayManagerUseCase;

    @GetMapping
    public Flux<RelayManagerResponse> listRelayManagers() {
        return relayManagerUseCase.listRelayManagers();
    }
}
