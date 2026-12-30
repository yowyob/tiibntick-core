package com.yowyob.tiibntick.core.billing.wallet.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.billing.wallet.application.service.ReconciliationService;
import com.yowyob.tiibntick.core.billing.wallet.application.service.StatementService;
import com.yowyob.tiibntick.core.billing.wallet.application.service.UnpaidSettlementService;
import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Unpaid settlements, monthly statements and the Core↔Kernel check (D-367, D-369). The statement of a relay, an agency
 * or a courier is read by the party itself and, for any party, by the administrator; both with a CSV export.
 */
@RestController
@Tag(name = "Settlement board and statements", description = "Unpaid settlements, monthly statements (CSV), daily check")
public class MoneyBoardController {

    private final UnpaidSettlementService unpaid;
    private final StatementService statements;
    private final ReconciliationService reconciliation;

    public MoneyBoardController(UnpaidSettlementService unpaid, StatementService statements,
                                ReconciliationService reconciliation) {
        this.unpaid = unpaid;
        this.statements = statements;
        this.reconciliation = reconciliation;
    }

    public record UnpaidView(UUID id, String referenceType, UUID referenceId, UUID payerUserId, UUID payeeUserId,
                             BigDecimal amount, String currency, Instant createdAt, long ageDays, int reminders,
                             Instant lastRemindedAt) {
    }

    public record LineView(UUID settlementId, String referenceType, UUID referenceId, BigDecimal amount,
                           BigDecimal commission, String currency, String method, String status, Instant at) {
    }

    public record StatementView(UUID partyId, String month, String currency, BigDecimal totalPaid,
                                BigDecimal totalUnpaid, BigDecimal totalCommission, List<LineView> lines) {
        static StatementView of(StatementService.Statement s) {
            return new StatementView(s.partyId(), s.month(), s.currency(), s.paid(), s.unpaid(), s.commission(),
                    s.lines().stream().map(l -> new LineView(l.settlementId(), l.referenceType(), l.referenceId(),
                            l.amount(), l.commission(), l.currency(), l.method(), l.status(), l.at())).toList());
        }
    }

    public record SettlementView(UUID id, String status, String referenceType, UUID referenceId, BigDecimal amount) {
    }

    // ── administrator: unpaid board ─────────────────────────────────────────

    @Operation(summary = "Unpaid settlements, oldest first (TNT_ADMIN)",
            description = "Filter by reference type (RELAY_DEPOSIT, AGENCY_SHARE, DELIVERY...) and by minimum age in "
                    + "days. 100 per page at most. Each one is raised again as a money case after the reminder delay.")
    @GetMapping("/api/v1/admin/settlements/unpaid")
    @RequirePermission(resource = "escrow-admin", action = "read")
    public Mono<List<UnpaidView>> unpaidBoard(@RequestParam(required = false) String type,
                                              @RequestParam(required = false) Integer olderThanDays,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "20") int size) {
        return unpaid.list(type, olderThanDays, page, size).map(rows -> rows.stream().map(r -> new UnpaidView(
                r.settlement().id(), r.settlement().referenceType(), r.settlement().referenceId(),
                r.settlement().payerUserId(), r.settlement().payeeUserId(), r.settlement().amount(),
                r.settlement().currency(), r.settlement().createdAt(), r.ageDays(), r.settlement().reminderCount(),
                r.settlement().lastRemindedAt())).toList());
    }

    @Operation(summary = "Mark an unpaid settlement paid once settled by hand (TNT_ADMIN)",
            description = "The note is mandatory and journaled. 404 unknown settlement; 409 not unpaid.")
    @PostMapping("/api/v1/admin/settlements/{id}/mark-paid")
    @RequirePermission(resource = "escrow-admin", action = "manage")
    public Mono<SettlementView> markPaid(@PathVariable UUID id,
                                         @Parameter(hidden = true) @CurrentUser TntUserIdentity admin,
                                         @RequestParam String note) {
        return unpaid.markPaid(id, admin.userId(), note).map(s -> new SettlementView(s.getId(),
                s.getStatus().name(), s.getReferenceType(), s.getReferenceId(), s.getAmount()));
    }

    @Operation(summary = "Run the Core↔Kernel check now (TNT_ADMIN)",
            description = "Same check as the daily one: one money case per gap. Returns what was checked and the gaps.")
    @PostMapping("/api/v1/admin/reconciliation/run")
    @RequirePermission(resource = "escrow-admin", action = "manage")
    public Mono<ReconciliationService.Result> runReconciliation() {
        return reconciliation.run();
    }

    // ── statements ──────────────────────────────────────────────────────────

    @Operation(summary = "My monthly statement (relay, agency, courier)",
            description = "month = YYYY-MM (UTC). Includes the settlements paid to me and to my organisation.")
    @GetMapping("/api/v1/billing/statements/mine")
    @RequirePermission(resource = "wallet", action = "read")
    public Mono<StatementView> mine(@RequestParam String month,
                                    @CurrentUser(required = false) TntSecurityContext ctx) {
        return caller(ctx).flatMap(c -> statements.statement(c, month, ctx.organizationId()))
                .map(StatementView::of);
    }

    @Operation(summary = "My monthly statement as CSV")
    @GetMapping(value = "/api/v1/billing/statements/mine.csv", produces = "text/csv")
    @RequirePermission(resource = "wallet", action = "read")
    public Mono<ResponseEntity<byte[]>> mineCsv(@RequestParam String month,
                                                @CurrentUser(required = false) TntSecurityContext ctx) {
        return caller(ctx).flatMap(c -> statements.statement(c, month, ctx.organizationId())).map(s -> csv(s));
    }

    @Operation(summary = "Monthly statement of any party (TNT_ADMIN)")
    @GetMapping("/api/v1/admin/statements")
    @RequirePermission(resource = "escrow-admin", action = "read")
    public Mono<StatementView> statement(@RequestParam UUID partyId, @RequestParam String month) {
        return statements.statement(partyId, month).map(StatementView::of);
    }

    @Operation(summary = "Monthly statement of any party as CSV (TNT_ADMIN)")
    @GetMapping(value = "/api/v1/admin/statements.csv", produces = "text/csv")
    @RequirePermission(resource = "escrow-admin", action = "read")
    public Mono<ResponseEntity<byte[]>> statementCsv(@RequestParam UUID partyId, @RequestParam String month) {
        return statements.statement(partyId, month).map(MoneyBoardController::csv);
    }

    private static ResponseEntity<byte[]> csv(StatementService.Statement s) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"statement-" + s.partyId() + "-" + s.month() + ".csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(StatementService.toCsv(s).getBytes(StandardCharsets.UTF_8));
    }

    private static Mono<UUID> caller(TntSecurityContext ctx) {
        return ctx == null || ctx.userId() == null
                ? Mono.error(new AccessDeniedException("Authentication required")) : Mono.just(ctx.userId());
    }

    @ExceptionHandler(WalletSettlementException.class)
    public Mono<ProblemDetail> onSettlement(WalletSettlementException ex) {
        return Mono.just(MoneyProblems.of(ex));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public Mono<ProblemDetail> onBadRequest(IllegalArgumentException ex) {
        return Mono.just(MoneyProblems.badRequest(ex.getMessage()));
    }
}
