package com.yowyob.tiibntick.core.tp.adapter.in.web;

import com.yowyob.tiibntick.common.admin.AdminListQuery;
import com.yowyob.tiibntick.common.admin.AdminPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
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
 * Lists for the platform administrators over the third-party module: the KYC records to review and the ratings, of
 * every tenant. Read-only, {@code snake_case} keys, {@code X-Total-Count}.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Third-party administration lists", description = "KYC records and ratings of every tenant")
public class TpAdminListsController {

    private final DatabaseClient db;

    public TpAdminListsController(DatabaseClient db) {
        this.db = db;
    }

    @Operation(summary = "KYC records (permission actor:approve)",
            description = "Filters: status (e.g. PENDING), tenantId, thirdPartyId; q searches the document number. "
                    + "The documents themselves are never listed (storage keys stay out). Newest submission first.")
    @GetMapping("/tnt-tp/kyc")
    @RequirePermission(resource = "actor", action = "approve")
    public Mono<ResponseEntity<List<Map<String, Object>>>> kyc(
            @RequestParam(required = false) String status, @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) UUID thirdPartyId, @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return AdminListQuery.of("id, tenant_id, third_party_id, document_type, document_number, "
                                + "document_expiry_date, status, rejection_reason, reviewed_by, submitted_at, "
                                + "reviewed_at, created_at",
                        "tnt_kyc_records",
                        List.of("id", "tenant_id", "third_party_id", "document_type", "document_number",
                                "document_expiry_date", "status", "rejection_reason", "reviewed_by", "submitted_at",
                                "reviewed_at", "created_at"), "submitted_at DESC NULLS LAST, id")
                .eq("status", "status", upper(status)).eq("tenant_id", "tenant_id", tenantId)
                .eq("third_party_id", "third_party_id", thirdPartyId).search(q, "document_number")
                .execute(db, page, size).map(AdminPage::toResponse);
    }

    @Operation(summary = "Ratings of every tenant (TNT_ADMIN)",
            description = "Filters: tenantId, ratedId (the person or business rated), subjectKind; q searches the "
                    + "comment and the mission. Newest first, 100 per page at most.")
    @GetMapping("/admin/ratings")
    @PreAuthorize("hasRole('TNT_ADMIN')")
    public Mono<ResponseEntity<List<Map<String, Object>>>> ratings(
            @RequestParam(required = false) String q, @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) UUID ratedId, @RequestParam(required = false) String subjectKind,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return AdminListQuery.of("id, tenant_id, rated_third_party_id, rater_actor_id, mission_id, score, comment, "
                                + "subject_kind, rating_context, moderated_at, created_at",
                        "tnt_tp_ratings",
                        List.of("id", "tenant_id", "rated_third_party_id", "rater_actor_id", "mission_id", "score",
                                "comment", "subject_kind", "rating_context", "moderated_at", "created_at"),
                        "created_at DESC, id")
                .eq("tenant_id", "tenant_id", tenantId).eq("rated_third_party_id", "rated", ratedId)
                .eq("subject_kind", "subject_kind", upper(subjectKind)).search(q, "comment", "mission_id")
                .execute(db, page, size).map(AdminPage::toResponse);
    }

    private static String upper(String s) {
        return s == null || s.isBlank() ? null : s.trim().toUpperCase(Locale.ROOT);
    }
}
