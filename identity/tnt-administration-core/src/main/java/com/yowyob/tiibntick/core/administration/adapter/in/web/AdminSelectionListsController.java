package com.yowyob.tiibntick.core.administration.adapter.in.web;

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
 * The lists an administration screen needs to pick an identifier instead of typing it (roles granted, freelancer
 * organisations, tenants, users). Read-only, every tenant, TNT_ADMIN, {@code snake_case} keys,
 * {@code X-Total-Count} on every list.
 *
 * <p>The Kernel owns tenants and user accounts and offers no list of them: the tenants and the users listed here are
 * those the Core knows (a tenant that owns a delivery, an announcement, an agency, an organisation or a role grant; a
 * user with a Go profile or a role grant). Names are known only where a profile carries one.
 */
@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Administration selection lists", description = "TNT_ADMIN lists to pick an identifier")
public class AdminSelectionListsController {

    private final DatabaseClient db;

    public AdminSelectionListsController(DatabaseClient db) {
        this.db = db;
    }

    @Operation(summary = "Role grants (TNT_ADMIN)",
            description = "Filters: userId, tenantId, roleCode. Newest first, 100 per page at most.")
    @GetMapping("/roles/assignments")
    @RequirePermission(resource = "selection-admin", action = "read")
    public Mono<ResponseEntity<List<Map<String, Object>>>> assignments(
            @RequestParam(required = false) UUID userId, @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) String roleCode, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return AdminListQuery.of("a.id, a.tenant_id, a.user_id, a.role_id, r.code AS role_code, r.name AS role_name, "
                                + "a.scope_type, a.scope_id, a.created_at",
                        "tnt_user_role_assignments a LEFT JOIN tnt_roles r ON r.id = a.role_id",
                        List.of("id", "tenant_id", "user_id", "role_id", "role_code", "role_name", "scope_type",
                                "scope_id", "created_at"), "a.created_at DESC, a.id")
                .eq("a.user_id", "user_id", userId).eq("a.tenant_id", "tenant_id", tenantId)
                .eq("r.code", "role_code", roleCode)
                .execute(db, page, size).map(AdminPage::toResponse);
    }

    @Operation(summary = "Freelancer organisations (TNT_ADMIN)",
            description = "Filters: status (registration status), kycStatus (KYC level), tenantId; q searches the trade "
                    + "name and the tax id. Newest first, 100 per page at most.")
    @GetMapping("/freelancer-orgs")
    @RequirePermission(resource = "selection-admin", action = "read")
    public Mono<ResponseEntity<List<Map<String, Object>>>> freelancerOrgs(
            @RequestParam(required = false) String q, @RequestParam(required = false) String status,
            @RequestParam(required = false) String kycStatus, @RequestParam(required = false) String tenantId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return AdminListQuery.of("id, organization_id, tenant_id, trade_name, owner_actor_id, registration_status, "
                                + "kyc_level, trust_score, tax_id, created_at",
                        "tnt_freelancer_organization",
                        List.of("id", "organization_id", "tenant_id", "trade_name", "owner_actor_id",
                                "registration_status", "kyc_level", "trust_score", "tax_id", "created_at"),
                        "created_at DESC, id")
                .eq("registration_status", "status", upper(status)).eq("kyc_level", "kyc", upper(kycStatus))
                .eq("tenant_id", "tenant_id", tenantId).search(q, "trade_name", "tax_id")
                .execute(db, page, size).map(AdminPage::toResponse);
    }

    @Operation(summary = "Tenants known to the Core (TNT_ADMIN)",
            description = "id and name (the name of its first agency, when it has one); q searches both. The Kernel "
                    + "owns the list of tenants: this is the set the Core has data for.")
    @GetMapping("/tenants")
    @RequirePermission(resource = "selection-admin", action = "read")
    public Mono<ResponseEntity<List<Map<String, Object>>>> tenants(
            @RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String known = "(SELECT tenant_id::text AS id FROM tnt_delivery_announcements "
                + "UNION SELECT tenant_id::text FROM tnt_deliveries "
                + "UNION SELECT tenant_id::text FROM agency_org.agencies "
                + "UNION SELECT tenant_id::text FROM tnt_user_role_assignments WHERE tenant_id IS NOT NULL "
                + "UNION SELECT tenant_id FROM tnt_freelancer_organization WHERE tenant_id IS NOT NULL) k";
        return AdminListQuery.of("k.id AS id, (SELECT a.name FROM agency_org.agencies a WHERE a.tenant_id::text = k.id "
                                + "ORDER BY a.created_at LIMIT 1) AS name",
                        known, List.of("id", "name"), "k.id")
                .search(q, "k.id", "COALESCE((SELECT a.name FROM agency_org.agencies a WHERE a.tenant_id::text = k.id "
                        + "ORDER BY a.created_at LIMIT 1), '')")
                .execute(db, page, size).map(AdminPage::toResponse);
    }

    @Operation(summary = "Users known to the Core (TNT_ADMIN)",
            description = "id, name, e-mail where a Go profile carries them; q searches name, e-mail and id. The "
                    + "Kernel owns the user accounts and offers no search: this is the set the Core has seen "
                    + "(a Go profile, or a role grant).")
    @GetMapping("/users")
    @RequirePermission(resource = "selection-admin", action = "read")
    public Mono<ResponseEntity<List<Map<String, Object>>>> users(
            @RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String known = "(SELECT u.core_user_id AS id, btrim(u.first_name || ' ' || u.last_name) AS name, u.email AS email "
                + "FROM gofp_users u "
                + "UNION SELECT a.user_id, NULL, NULL FROM tnt_user_role_assignments a "
                + "WHERE a.user_id NOT IN (SELECT core_user_id FROM gofp_users)) k";
        return AdminListQuery.of("k.id, k.name, k.email", known, List.of("id", "name", "email"),
                        "k.name NULLS LAST, k.id")
                .search(q, "k.id::text", "COALESCE(k.name, '')", "COALESCE(k.email, '')")
                .execute(db, page, size).map(AdminPage::toResponse);
    }

    private static String upper(String s) {
        return s == null || s.isBlank() ? null : s.trim().toUpperCase(Locale.ROOT);
    }
}
