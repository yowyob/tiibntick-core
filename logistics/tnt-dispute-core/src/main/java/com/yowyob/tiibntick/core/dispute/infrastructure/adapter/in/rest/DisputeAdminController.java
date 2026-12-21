package com.yowyob.tiibntick.core.dispute.infrastructure.adapter.in.rest;

import com.yowyob.tiibntick.core.dispute.application.port.outbound.IDisputeAdminQueryPort;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/**
 * The disputes of every tenant for the platform administrators (TNT_ADMIN). The tenant route
 * {@code GET /api/v1/disputes} stays limited to the tenant of the caller's token; this one is the platform view.
 */
@RestController
@RequestMapping("/api/v1/admin/disputes")
@Tag(name = "Dispute administration", description = "TNT_ADMIN list of the disputes of every tenant")
public class DisputeAdminController {

    static final int MAX_PAGE_SIZE = 100;

    private final IDisputeAdminQueryPort query;

    public DisputeAdminController(IDisputeAdminQueryPort query) {
        this.query = query;
    }

    @Operation(summary = "Disputes of every tenant (TNT_ADMIN)",
            description = "Newest first, 100 per page at most, X-Total-Count = total behind the filters. Filters: "
                    + "status, priority, category, tenantId, q (reference, tracking code).")
    @GetMapping
    @RequirePermission(resource = "dispute-admin", action = "read")
    public Mono<ResponseEntity<List<Map<String, Object>>>> list(
            @RequestParam(required = false) String status, @RequestParam(required = false) String priority,
            @RequestParam(required = false) String category, @RequestParam(required = false) String tenantId,
            @RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int n = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        long offset = (long) Math.max(0, page) * n;
        return query.list(upper(status), upper(priority), upper(category), tenantId, q, n, offset)
                .map(p -> ResponseEntity.ok().header("X-Total-Count", String.valueOf(p.total())).body(p.items()));
    }

    private static String upper(String s) {
        return s == null || s.isBlank() ? null : s.trim().toUpperCase(java.util.Locale.ROOT);
    }
}
