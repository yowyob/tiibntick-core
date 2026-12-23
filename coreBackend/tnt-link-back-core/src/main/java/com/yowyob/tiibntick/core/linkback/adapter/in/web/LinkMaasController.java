package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import com.yowyob.tiibntick.core.linkback.application.service.MaasGatewayService;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasEndpoint;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasScope;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Every user-level operation of Yowyob Location &amp; Maps under one address (D-236):
 * {@code /api/v1/platform/link/maas/<path of MAAS after /maas-api/v1>}, with the caller's own token. {@code GET /api/v1/platform/link/maas}
 * lists what is served. Administrator operations are under {@code /api/v1/platform/link/maas-admin}.
 */
@Tag(name = "Maps — all Yowyob Location & Maps operations", description = "Relay of the MAAS API with the caller's token")
@RestController
@RequestMapping("/api/v1/platform/link/maas")
@SecurityRequirement(name = "bearerAuth")
public class LinkMaasController extends MaasRelaySupport {

    private final MaasGatewayService gateway;

    public LinkMaasController(MaasGatewayService gateway) {
        super(gateway, "/api/v1/platform/link/maas", MaasScope.USER);
        this.gateway = gateway;
    }

    @Operation(summary = "Operations of Yowyob Location & Maps served to users")
    @GetMapping({"", "/"})
    public Flux<MaasEndpoint> operations() {
        return Flux.fromIterable(gateway.operations(MaasScope.USER));
    }

    @Operation(summary = "Relay to Yowyob Location & Maps (any operation of the catalogue, any HTTP method)")
    @RequestMapping("/**")
    public Mono<Void> relayAny(ServerWebExchange exchange) {
        return relay(exchange);
    }
}
