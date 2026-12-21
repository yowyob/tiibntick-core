package com.yowyob.tiibntick.core.agency.org.adapter.in.web;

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
 * The agencies of every tenant for the platform administrators (TNT_ADMIN). The tenant route
 * {@code GET /api/v1/tenants/{tenantId}/agency-registry/agencies} lists the agencies of one tenant; this one is the
 * platform view, so the agency section does not stop at the tenant of the administrator's session.
 */
@RestController
@RequestMapping("/api/v1/admin/agencies")
@Tag(name = "Agency administration", description = "TNT_ADMIN list of the agencies of every tenant")
public class AgencyAdminListController {

    private final DatabaseClient db;

    public AgencyAdminListController(DatabaseClient db) {
        this.db = db;
    }

    @Operation(summary = "Agencies of every tenant (TNT_ADMIN)",
            description = "Filters: status, type, tenantId; q searches name, code, registration number, city and "
                    + "e-mail. Newest first, 100 per page at most, X-Total-Count.")
    @GetMapping
    @RequirePermission(resource = "agency-admin", action = "read")
    public Mono<ResponseEntity<List<Map<String, Object>>>> list(
            @RequestParam(required = false) String q, @RequestParam(required = false) String status,
            @RequestParam(required = false) String type, @RequestParam(required = false) UUID tenantId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return AdminListQuery.of("id, tenant_id, name, agency_code, type, status, registration_number, addr_city, "
                                + "addr_country, contact_email, contact_phone, kernel_organization_id, created_at",
                        "agency_org.agencies",
                        List.of("id", "tenant_id", "name", "agency_code", "type", "status", "registration_number",
                                "addr_city", "addr_country", "contact_email", "contact_phone",
                                "kernel_organization_id", "created_at"), "created_at DESC, id")
                .eq("status", "status", upper(status)).eq("type", "type", upper(type))
                .eq("tenant_id", "tenant_id", tenantId)
                .search(q, "name", "agency_code", "registration_number", "addr_city", "contact_email")
                .execute(db, page, size).map(AdminPage::toResponse);
    }

    private static String upper(String s) {
        return s == null || s.isBlank() ? null : s.trim().toUpperCase(Locale.ROOT);
    }
}
