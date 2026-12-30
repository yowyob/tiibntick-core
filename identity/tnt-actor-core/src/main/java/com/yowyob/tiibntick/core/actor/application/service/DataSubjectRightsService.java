package com.yowyob.tiibntick.core.actor.application.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Rights of persons over their data, law 2024/017 (D-375): the person asks for an export or an erasure, an administrator
 * decides within {@link #DEADLINE_DAYS} days with a reason. The export gathers what the Core holds on the person; the
 * erasure deletes what the Core may delete and says what it keeps (the journals) and what it does not hold (the Kernel
 * account, the invoices, kept for the legal duration). A refused request needs a reason (open dispute, duty to keep).
 */
@Service
public class DataSubjectRightsService {

    private static final Logger log = LoggerFactory.getLogger(DataSubjectRightsService.class);

    public static final int DEADLINE_DAYS = 30;
    public static final int MIN_NOTE = 10;

    public record Request(UUID id, UUID userId, String kind, String status, Instant requestedAt, Instant dueAt,
                          boolean overdue, UUID decidedBy, Instant decidedAt, String decisionNote) { }

    public static class RightsException extends RuntimeException {
        public final boolean conflict;
        public final boolean notFound;

        public RightsException(String message, boolean conflict, boolean notFound) {
            super(message);
            this.conflict = conflict;
            this.notFound = notFound;
        }
    }

    private final DatabaseClient db;
    private final ObjectMapper mapper;

    public DataSubjectRightsService(DatabaseClient db, ObjectMapper mapper) {
        this.db = db;
        this.mapper = mapper;
    }

    // ── the person ────────────────────────────────────────────────────────────────────────────────────────────────

    public Mono<Request> ask(UUID tenantId, UUID userId, String kind) {
        if (!"EXPORT".equals(kind) && !"ERASURE".equals(kind)) {
            return Mono.error(new RightsException("kind must be EXPORT or ERASURE", false, false));
        }
        UUID id = UUID.randomUUID();
        return db.sql("INSERT INTO tnt_actor.tnt_data_subject_requests (id, tenant_id, user_id, kind, due_at) "
                        + "VALUES (:id, :t, :u, :k, :due)")
                .bind("id", id).bind("t", tenant(tenantId)).bind("u", userId).bind("k", kind)
                .bind("due", Instant.now().plus(Duration.ofDays(DEADLINE_DAYS)))
                .fetch().rowsUpdated()
                .onErrorMap(org.springframework.dao.DuplicateKeyException.class,
                        e -> new RightsException("A " + kind + " request is already waiting for a decision", true, false))
                .then(find(id));
    }

    public Flux<Request> mine(UUID userId) {
        return db.sql(SELECT + " WHERE user_id = :u ORDER BY requested_at DESC LIMIT 50").bind("u", userId)
                .map((r, m) -> map(r)).all();
    }

    /** The export of a completed EXPORT request, only for the person it belongs to. */
    public Mono<String> exportOf(UUID userId, UUID requestId) {
        return db.sql("SELECT result_json FROM tnt_actor.tnt_data_subject_requests WHERE id = :id AND user_id = :u "
                        + "AND kind = 'EXPORT' AND status = 'COMPLETED'")
                .bind("id", requestId).bind("u", userId).map((r, m) -> r.get("result_json", String.class)).one();
    }

    // ── the administration ────────────────────────────────────────────────────────────────────────────────────────

    public Flux<Request> list(String status) {
        String where = status == null || status.isBlank() ? "" : " WHERE status = :s";
        DatabaseClient.GenericExecuteSpec spec = db.sql(SELECT + where + " ORDER BY due_at LIMIT 200");
        if (!where.isEmpty()) {
            spec = spec.bind("s", status.trim().toUpperCase(java.util.Locale.ROOT));
        }
        return spec.map((r, m) -> map(r)).all();
    }

    public Mono<Request> decide(UUID requestId, boolean approve, String note, UUID adminId) {
        String reason = note == null ? "" : note.strip();
        if (reason.length() < MIN_NOTE) {
            return Mono.error(new RightsException("A reason of at least " + MIN_NOTE + " characters is required", false, false));
        }
        return find(requestId)
                .switchIfEmpty(Mono.error(new RightsException("Request not found", false, true)))
                .flatMap(req -> {
                    if (!"PENDING".equals(req.status())) {
                        return Mono.<Request>error(new RightsException("The request is already decided", true, false));
                    }
                    if (!approve) {
                        return finish(requestId, "REJECTED", adminId, reason, null);
                    }
                    Mono<String> result = "EXPORT".equals(req.kind()) ? buildExport(req.userId()) : erase(req.userId());
                    return result.flatMap(json -> finish(requestId, "COMPLETED", adminId, reason, json));
                });
    }

    // ── the work ──────────────────────────────────────────────────────────────────────────────────────────────────

    private static final Map<String, String> SECTIONS = new LinkedHashMap<>();

    static {
        SECTIONS.put("account", "SELECT to_jsonb(t) AS j FROM tnt_actor.tnt_user t WHERE t.user_id = :u");
        SECTIONS.put("history", "SELECT to_jsonb(t) AS j FROM tnt_actor.tnt_user_history t WHERE t.user_id = :u ORDER BY t.at");
        SECTIONS.put("supportMessages", "SELECT to_jsonb(t) AS j FROM tnt_actor.tnt_user_support_message t WHERE t.user_id = :u ORDER BY t.created_at");
        SECTIONS.put("language", "SELECT to_jsonb(t) AS j FROM i18n.user_language_preference t WHERE t.user_id = :u");
        SECTIONS.put("devices", "SELECT jsonb_build_object('deviceId', t.device_id, 'registeredAt', t.registered_at) AS j "
                + "FROM agency_sync.device_registrations t WHERE t.user_id = :u");
        SECTIONS.put("files", "SELECT jsonb_build_object('id', t.id, 'type', t.media_type, 'name', t.original_file_name, "
                + "'size', t.size_bytes, 'uploadedAt', t.uploaded_at) AS j FROM tnt_media.media_files t WHERE t.owner_user_id = :u");
        // product profiles (Go, relay, client): identity fields only
        SECTIONS.put("clientProfiles", "SELECT jsonb_build_object('id', t.id, 'status', t.actor_status) AS j "
                + "FROM tnt_actor.client_profiles t WHERE t.actor_id = :u");
        SECTIONS.put("freelancerProfiles", "SELECT jsonb_build_object('id', t.id, 'status', t.actor_status) AS j "
                + "FROM tnt_actor.freelancer_profiles t WHERE t.actor_id = :u");
        SECTIONS.put("goAccount", "SELECT jsonb_build_object('firstName', t.first_name, 'lastName', t.last_name, "
                + "'email', t.email, 'phone', t.phone, 'photo', t.profile_photo_url, 'idCardNumber', t.cni_number, "
                + "'taxNumber', t.nui, 'status', t.status, 'createdAt', t.created_at) AS j FROM gofp_users t WHERE t.core_user_id = :u");
        SECTIONS.put("goFreelancer", "SELECT jsonb_build_object('id', t.id, 'commercialName', t.commercial_name) AS j "
                + "FROM gofp_freelancers t WHERE t.core_user_id = :u");
        SECTIONS.put("goClient", "SELECT jsonb_build_object('id', t.id, 'status', t.status, 'loyalty', t.loyalty_status, "
                + "'orders', t.total_orders) AS j FROM gofp_clients t WHERE t.core_user_id = :u");
        SECTIONS.put("settlements", "SELECT jsonb_build_object('id', t.id, 'type', t.reference_type, 'amount', t.amount, "
                + "'currency', t.currency, 'status', t.status, 'createdAt', t.created_at) AS j FROM billing.wallet_settlements t "
                + "WHERE t.payer_user_id = :u OR t.payee_user_id = :u ORDER BY t.created_at");
    }

    Mono<String> buildExport(UUID userId) {
        return Flux.fromIterable(SECTIONS.entrySet())
                .concatMap(e -> db.sql(e.getValue()).bind("u", userId).map((r, m) -> r.get("j", String.class)).all()
                        .collectList()
                        .onErrorResume(err -> {
                            // a module that is not installed has no table: its section is absent, the others are exported
                            log.warn("Export section {} unavailable: {}", e.getKey(), err.getMessage());
                            return Mono.just(List.<String>of());
                        })
                        .map(rows -> Map.entry(e.getKey(), rows)))
                .collectList()
                .map(sections -> {
                    StringBuilder json = new StringBuilder("{\"userId\":\"").append(userId).append("\",\"generatedAt\":\"")
                            .append(Instant.now()).append("\",\"sections\":{");
                    boolean first = true;
                    for (var s : sections) {
                        json.append(first ? "" : ",").append('"').append(s.getKey()).append("\":[")
                                .append(String.join(",", s.getValue())).append(']');
                        first = false;
                    }
                    return json.append("},\"notHeldHere\":[\"Kernel account (name, e-mail, phone)\"]}").toString();
                });
    }

    private static final String[][] ERASURES = {
            {"supportMessages", "DELETE FROM tnt_actor.tnt_user_support_message WHERE user_id = :u"},
            {"language", "DELETE FROM i18n.user_language_preference WHERE user_id = :u"},
            {"devices", "DELETE FROM agency_sync.device_registrations WHERE user_id = :u"},
            // the Go identity is anonymised, not deleted: deliveries and invoices still point at the row
            {"goAccountAnonymised", "UPDATE gofp_users SET first_name = 'Deleted', last_name = 'person', "
                    + "email = 'erased+' || id::text || '@invalid.local', phone = NULL, cni_number = NULL, nui = NULL, "
                    + "profile_photo_url = NULL, is_active = FALSE, status = 'ERASED' WHERE core_user_id = :u"},
            {"goFreelancerNameCleared", "UPDATE gofp_freelancers SET commercial_name = NULL WHERE core_user_id = :u"},
            // the files are not deleted here: their expiry makes the purge job remove them with their stored object
            {"filesMarkedForRemoval", "UPDATE tnt_media.media_files SET expires_at = LEAST(COALESCE(expires_at, now()::timestamp), now()::timestamp) "
                    + "WHERE owner_user_id = :u"},
    };

    Mono<String> erase(UUID userId) {
        return Flux.fromArray(ERASURES)
                .concatMap(e -> db.sql(e[1]).bind("u", userId).fetch().rowsUpdated()
                        .onErrorResume(err -> {
                            log.warn("Erasure step {} unavailable: {}", e[0], err.getMessage());
                            return Mono.just(-1L);
                        })
                        .map(n -> Map.entry(e[0], n)))
                .collectList()
                .map(steps -> {
                    Map<String, Object> out = new LinkedHashMap<>();
                    Map<String, Long> done = new LinkedHashMap<>();
                    steps.forEach(s -> done.put(s.getKey(), s.getValue()));
                    out.put("processed", done);
                    out.put("kept", List.of("history of sanctions and identity checks (append-only journal)",
                            "invoices, credit notes and settlements (kept for the legal duration, accounting)",
                            "deliveries and ratings that point at the anonymised Go account (the row stays, the identity is gone)",
                            "administration journal"));
                    out.put("notHeldHere", List.of("Kernel account (name, e-mail, phone): erase it in the Kernel"));
                    try {
                        return mapper.writeValueAsString(out);
                    } catch (Exception ex) {
                        throw new IllegalStateException(ex);
                    }
                });
    }

    private Mono<Request> finish(UUID id, String status, UUID adminId, String note, String resultJson) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("UPDATE tnt_actor.tnt_data_subject_requests SET status = :s, "
                        + "decided_by = :by, decided_at = now(), decision_note = :n, result_json = :r "
                        + "WHERE id = :id AND status = 'PENDING'")
                .bind("s", status).bind("by", adminId).bind("n", note).bind("id", id);
        spec = resultJson == null ? spec.bindNull("r", String.class) : spec.bind("r", resultJson);
        return spec.fetch().rowsUpdated()
                .flatMap(n -> n == 0 ? Mono.<Request>error(new RightsException("The request is already decided", true, false))
                        : find(id));
    }

    private Mono<Request> find(UUID id) {
        return db.sql(SELECT + " WHERE id = :id").bind("id", id).map((r, m) -> map(r)).one();
    }

    private static final String SELECT = "SELECT id, user_id, kind, status, requested_at, due_at, decided_by, decided_at, "
            + "decision_note FROM tnt_actor.tnt_data_subject_requests";

    private static Request map(io.r2dbc.spi.Readable r) {
        Instant due = r.get("due_at", Instant.class);
        String status = r.get("status", String.class);
        return new Request(r.get("id", UUID.class), r.get("user_id", UUID.class), r.get("kind", String.class), status,
                r.get("requested_at", Instant.class), due, "PENDING".equals(status) && due != null && due.isBefore(Instant.now()),
                r.get("decided_by", UUID.class), r.get("decided_at", Instant.class), r.get("decision_note", String.class));
    }

    private static UUID tenant(UUID t) {
        return t == null ? new UUID(0, 0) : t;
    }
}
