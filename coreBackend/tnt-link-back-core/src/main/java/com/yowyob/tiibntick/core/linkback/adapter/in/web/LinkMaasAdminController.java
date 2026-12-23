package com.yowyob.tiibntick.core.linkback.adapter.in.web;

import com.yowyob.tiibntick.core.linkback.application.service.MaasGatewayService;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasEndpoint;
import com.yowyob.tiibntick.core.linkback.domain.model.maas.MaasScope;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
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
 * The administrator operations of Yowyob Location &amp; Maps (D-236): moderation of places and incidents, ingestion of
 * geographic data, analytics, creation of zones, routing profiles and offline packages. MAAS authorises per Kernel
 * client, not per person, so the Core keeps these to platform administrators ({@code gofp-admin:manage}).
 */
@Tag(name = "Maps administration (administrator)", description = "TNT_ADMIN: moderation, ingestion, analytics of Yowyob Location & Maps")
@RestController
@RequestMapping("/api/v1/platform/link/maas-admin")
@SecurityRequirement(name = "bearerAuth")
public class LinkMaasAdminController extends MaasRelaySupport {

    private final MaasGatewayService gateway;

    public LinkMaasAdminController(MaasGatewayService gateway) {
        super(gateway, "/api/v1/platform/link/maas-admin", MaasScope.ADMIN);
        this.gateway = gateway;
    }

    @Operation(summary = "Administrator operations of Yowyob Location & Maps (TNT_ADMIN)")
    @RequirePermission(resource = "gofp-admin", action = "manage")
    @GetMapping({"", "/"})
    public Flux<MaasEndpoint> operations() {
        return Flux.fromIterable(gateway.operations(MaasScope.ADMIN));
    }

    @Operation(summary = "Relay to Yowyob Location & Maps, administrator operations (TNT_ADMIN)")
    @RequirePermission(resource = "gofp-admin", action = "manage")
    @RequestMapping("/**")
    public Mono<Void> relayAny(ServerWebExchange exchange) {
        return relay(exchange);
    }
}
