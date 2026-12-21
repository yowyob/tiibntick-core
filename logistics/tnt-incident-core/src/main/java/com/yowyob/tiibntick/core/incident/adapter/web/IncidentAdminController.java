package com.yowyob.tiibntick.core.incident.adapter.web;

import com.yowyob.tiibntick.core.incident.adapter.persistence.IncidentAdminQueryAdapter;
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
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The incidents of every tenant for the platform administrators (TNT_ADMIN): the queue the support works from. The
 * tenant route {@code GET /api/v1/incidents} requires a {@code tenantId} equal to the caller's token.
 */
@RestController
@RequestMapping("/api/v1/admin/incidents")
@Tag(name = "Incident administration", description = "TNT_ADMIN list of the incidents of every tenant")
public class IncidentAdminController {

    static final int MAX_PAGE_SIZE = 100;

    private final IncidentAdminQueryAdapter query;

    public IncidentAdminController(IncidentAdminQueryAdapter query) {
        this.query = query;
    }

    @Operation(summary = "Incidents of every tenant (TNT_ADMIN)",
            description = "Newest first, 100 per page at most, X-Total-Count = total behind the filters. Filters: "
                    + "status, severity, tenantId, agencyId, q (reference, tracking code, description).")
    @GetMapping
    @RequirePermission(resource = "incident-admin", action = "read")
    public Mono<ResponseEntity<List<Map<String, Object>>>> list(
            @RequestParam(required = false) String status, @RequestParam(required = false) String severity,
            @RequestParam(required = false) UUID tenantId, @RequestParam(required = false) UUID agencyId,
            @RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int n = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        long offset = (long) Math.max(0, page) * n;
        return query.list(upper(status), upper(severity), tenantId, agencyId, q, n, offset)
                .map(p -> ResponseEntity.ok().header("X-Total-Count", String.valueOf(p.total())).body(p.items()));
    }

    private static String upper(String s) {
        return s == null || s.isBlank() ? null : s.trim().toUpperCase(Locale.ROOT);
    }
}
