package com.yowyob.tiibntick.core.geo.adapter.in.web;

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
 * The relay hubs and the points of interest of every tenant for the platform administrators (TNT_ADMIN), to pick one
 * by name instead of typing its identifier. Read-only, {@code snake_case} keys, {@code X-Total-Count}.
 */
@RestController
@RequestMapping("/api/v1/admin/geo")
@Tag(name = "Geography administration", description = "TNT_ADMIN lists of hubs and points of interest")
public class GeoAdminListController {

    private final DatabaseClient db;

    public GeoAdminListController(DatabaseClient db) {
        this.db = db;
    }

    @Operation(summary = "Relay hubs of every tenant (TNT_ADMIN)",
            description = "Filters: tenantId, status; q searches the hub's name and its city code. A hub is named by "
                    + "its road node. Newest first, 100 per page at most.")
    @GetMapping("/hubs")
    @RequirePermission(resource = "geo-admin", action = "read")
    public Mono<ResponseEntity<List<Map<String, Object>>>> hubs(
            @RequestParam(required = false) String q, @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) String status, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return AdminListQuery.of("h.id, h.tenant_id, h.branch_id, h.node_id, n.name AS name, n.city_code AS city_code, "
                                + "h.status, h.capacity_slots, h.current_occupancy, h.operator_actor_id, h.created_at",
                        "tnt_geography.relay_hubs h LEFT JOIN tnt_geography.road_nodes n ON n.id = h.node_id",
                        List.of("id", "tenant_id", "branch_id", "node_id", "name", "city_code", "status",
                                "capacity_slots", "current_occupancy", "operator_actor_id", "created_at"),
                        "h.created_at DESC, h.id")
                .eq("h.tenant_id", "tenant_id", tenantId).eq("h.status", "status", upper(status))
                .search(q, "n.name", "n.city_code")
                .execute(db, page, size).map(AdminPage::toResponse);
    }

    @Operation(summary = "Points of interest of every tenant (TNT_ADMIN)",
            description = "Filters: tenantId, verified; q searches the name, the type, the description and the city "
                    + "code. Newest first, 100 per page at most.")
    @GetMapping("/pois")
    @RequirePermission(resource = "geo-admin", action = "read")
    public Mono<ResponseEntity<List<Map<String, Object>>>> pois(
            @RequestParam(required = false) String q, @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) Boolean verified, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return AdminListQuery.of("id, tenant_id, name, type, latitude, longitude, description, city_code, "
                                + "is_verified AS verified, created_at",
                        "tnt_geography.points_of_interest",
                        List.of("id", "tenant_id", "name", "type", "latitude", "longitude", "description",
                                "city_code", "verified", "created_at"), "created_at DESC, id")
                .eq("tenant_id", "tenant_id", tenantId).flag("is_verified", "verified", verified)
                .search(q, "name", "type", "description", "city_code")
                .execute(db, page, size).map(AdminPage::toResponse);
    }

    private static String upper(String s) {
        return s == null || s.isBlank() ? null : s.trim().toUpperCase(Locale.ROOT);
    }
}
