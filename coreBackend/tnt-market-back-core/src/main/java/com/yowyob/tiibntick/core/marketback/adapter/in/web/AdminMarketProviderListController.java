package com.yowyob.tiibntick.core.marketback.adapter.in.web;

import com.yowyob.tiibntick.common.admin.AdminListQuery;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import com.yowyob.tiibntick.common.admin.AdminPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The providers of the marketplace, whatever their moderation status, to pick one by name (TNT_ADMIN). A provider is
 * read through its listing; the moderation queue ({@code /api/v1/admin/market/listings/pending-moderation}) only
 * shows the ones waiting for a decision.
 */
@RestController
@RequestMapping("/api/v1/admin/market/providers")
@Tag(name = "Market administration", description = "TNT_ADMIN list of the marketplace providers")
public class AdminMarketProviderListController {

    private final DatabaseClient db;

    public AdminMarketProviderListController(DatabaseClient db) {
        this.db = db;
    }

    @Operation(summary = "Marketplace providers (TNT_ADMIN)",
            description = "Filters: status, providerType, tenantId; q searches the display name, the e-mail and the "
                    + "provider id. Newest first, 100 per page at most.")
    @GetMapping
    @RequirePermission(resource = "market-provider-admin", action = "read")
    public Mono<ResponseEntity<List<Map<String, Object>>>> list(
            @RequestParam(required = false) String q, @RequestParam(required = false) String status,
            @RequestParam(required = false) String providerType, @RequestParam(required = false) String tenantId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return AdminListQuery.of("provider_id, id AS listing_id, tenant_id, display_name, provider_type, status, "
                                + "visibility, contact_email, contact_phone, average_rating, total_reviews, "
                                + "published_at, created_at",
                        "tnt_market.market_listings",
                        List.of("provider_id", "listing_id", "tenant_id", "display_name", "provider_type", "status",
                                "visibility", "contact_email", "contact_phone", "average_rating", "total_reviews",
                                "published_at", "created_at"), "created_at DESC, id")
                .eq("status", "status", upper(status)).eq("provider_type", "provider_type", upper(providerType))
                .eq("tenant_id", "tenant_id", tenantId)
                .search(q, "display_name", "contact_email", "provider_id::text")
                .execute(db, page, size).map(AdminPage::toResponse);
    }

    private static String upper(String s) {
        return s == null || s.isBlank() ? null : s.trim().toUpperCase(Locale.ROOT);
    }
}
