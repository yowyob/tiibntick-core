package com.yowyob.tiibntick.core.marketback.adapter.in.web;

import com.yowyob.tiibntick.core.marketback.application.security.MarketAccess;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/**
 * What the signed-in person may do in the Market, so a screen shows only what the Core will accept. The Core still decides
 * every action (a refusal stays a 403 / a rejected offline operation); this only lets the interface avoid offering what is
 * certain to be refused.
 */
@Tag(name = "Market Access", description = "The caller's Market permissions")
@RestController
@RequestMapping("/api/v1/platform/market/me")
@RequiredArgsConstructor
public class MarketAccessController {

    /** Every permission a Market screen can depend on: end-user functions and the administration ones. */
    static final List<String> CANDIDATES = List.of(
            "market-listing:write", "market-offer:write", "market-campaign:write", "market-contract:write",
            "market-contract:sign", "market-quote:create", "market-quote:respond", "market-order:create",
            "market-order:manage", "market-review:create",
            "market-commerce-admin:read", "market-commerce-admin:manage",
            "market-moderation-admin:read", "market-moderation-admin:manage", "market-provider-admin:read");

    private final MarketAccess access;

    @Operation(summary = "Market permissions the caller holds now or receives at first use")
    @GetMapping("/access")
    public Mono<Map<String, Object>> access() {
        return access.permissionsHeld(CANDIDATES).map(held -> Map.of(
                "permissions", held,
                "admin", held.contains("market-commerce-admin:manage")));
    }
}
