package com.yowyob.tiibntick.core.billing.report.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

/**
 * CSV exports for the accountants (D-384, MET-M-020): invoices, credit notes and settlements of the caller's tenant over
 * a period. Permission {@code report:export}. At most {@link #MAX_ROWS} rows (the header {@code X-Has-More} says when
 * the period holds more: narrow it). Cells starting with {@code = + - @} are prefixed so that a spreadsheet never runs
 * them as a formula.
 */
@RestController
@RequestMapping("/api/v1/admin/exports")
@Tag(name = "Administration", description = "CSV exports of invoices, credit notes and settlements")
public class AccountingExportController {

    static final int MAX_ROWS = 10_000;

    private final DatabaseClient db;

    public AccountingExportController(DatabaseClient db) {
        this.db = db;
    }

    @GetMapping(value = "/invoices.csv", produces = "text/csv")
    @RequirePermission(resource = "report", action = "export")
    @Operation(summary = "Invoices issued over a period, as CSV")
    public Mono<ResponseEntity<byte[]>> invoices(@Parameter(hidden = true) @CurrentUser TntUserIdentity user,
                                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return export("invoices", user, from, to,
                "SELECT invoice_number, country_code, status, issued_at, due_at, paid_at, subtotal_ex_tax_amount, "
                        + "total_tax_amount, net_amount_amount, net_amount_currency, client_id, issuer_org_id "
                        + "FROM tnt_invoices WHERE tenant_id = :t AND issued_at >= :lo::timestamptz AND issued_at < :hi::timestamptz "
                        + "ORDER BY issued_at, invoice_number LIMIT " + (MAX_ROWS + 1),
                List.of("number", "country", "status", "issued_at", "due_at", "paid_at", "subtotal_ex_tax", "tax", "total",
                        "currency", "client", "issuer_org"));
    }

    @GetMapping(value = "/credit-notes.csv", produces = "text/csv")
    @RequirePermission(resource = "report", action = "export")
    @Operation(summary = "Credit notes issued over a period, as CSV")
    public Mono<ResponseEntity<byte[]>> creditNotes(@Parameter(hidden = true) @CurrentUser TntUserIdentity user,
                                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return export("credit-notes", user, from, to,
                "SELECT number, original_invoice_id, status, issued_at, applied_at, amount_value, amount_currency, reason "
                        + "FROM tnt_credit_notes WHERE tenant_id = :t AND issued_at >= :lo::timestamptz AND issued_at < :hi::timestamptz "
                        + "ORDER BY issued_at, number LIMIT " + (MAX_ROWS + 1),
                List.of("number", "original_invoice", "status", "issued_at", "applied_at", "amount", "currency", "reason"));
    }

    @GetMapping(value = "/settlements.csv", produces = "text/csv")
    @RequirePermission(resource = "report", action = "export")
    @Operation(summary = "Settlements created over a period, as CSV")
    public Mono<ResponseEntity<byte[]>> settlements(@Parameter(hidden = true) @CurrentUser TntUserIdentity user,
                                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return export("settlements", user, from, to,
                "SELECT id, reference_type, reference_id, payer_user_id, payee_user_id, amount, currency, method, status, "
                        + "commission_rate, commission_amount, commission_status, created_at, paid_at "
                        + "FROM billing.wallet_settlements WHERE tenant_id = :t AND created_at >= :lo::timestamp AND created_at < :hi::timestamp "
                        + "ORDER BY created_at, id LIMIT " + (MAX_ROWS + 1),
                List.of("id", "reference_type", "reference_id", "payer", "payee", "amount", "currency", "method", "status",
                        "commission_rate", "commission", "commission_status", "created_at", "paid_at"));
    }

    private Mono<ResponseEntity<byte[]>> export(String name, TntUserIdentity user, LocalDate from, LocalDate to, String sql,
                                                List<String> header) {
        if (from.isAfter(to) || java.time.temporal.ChronoUnit.DAYS.between(from, to) >= 366) {
            return Mono.error(new IllegalArgumentException("The period must be ordered and at most 366 days"));
        }
        Instant lo = from.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant hi = to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        // wallet_settlements.created_at is a timestamp without time zone, written in UTC
        Object loArg = sql.contains("::timestamp ") ? java.time.LocalDateTime.ofInstant(lo, ZoneOffset.UTC) : lo;
        Object hiArg = sql.contains("::timestamp ") ? java.time.LocalDateTime.ofInstant(hi, ZoneOffset.UTC) : hi;
        return db.sql(sql).bind("t", user.tenantId()).bind("lo", loArg).bind("hi", hiArg)
                .map((row, meta) -> {
                    java.util.ArrayList<String> cells = new java.util.ArrayList<>();
                    for (int i = 0; i < header.size(); i++) {
                        Object v = row.get(i);
                        cells.add(v == null ? "" : String.valueOf(v));
                    }
                    return cells;
                }).all().collectList()
                .map(rows -> {
                    boolean more = rows.size() > MAX_ROWS;
                    StringBuilder csv = new StringBuilder(String.join(",", header)).append("\r\n");
                    for (List<String> r : rows.subList(0, Math.min(rows.size(), MAX_ROWS))) {
                        csv.append(String.join(",", r.stream().map(AccountingExportController::cell).toList())).append("\r\n");
                    }
                    return ResponseEntity.ok()
                            .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                            .header(HttpHeaders.CONTENT_DISPOSITION,
                                    "attachment; filename=\"" + name + "-" + from + "-" + to + ".csv\"")
                            .header("X-Has-More", String.valueOf(more))
                            .body(csv.toString().getBytes(StandardCharsets.UTF_8));
                });
    }

    /** One CSV cell: quoted when needed, and never starting with a character a spreadsheet takes as a formula. */
    static String cell(String raw) {
        String v = raw == null ? "" : raw;
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0 && !v.matches("-?\\d+(\\.\\d+)?")) {
            v = "'" + v;
        }
        if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            v = "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public Mono<ProblemDetail> invalid(IllegalArgumentException e) {
        return Mono.just(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage()));
    }
}
