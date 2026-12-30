package com.yowyob.tiibntick.core.billing.wallet.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.billing.wallet.application.service.CashClosureService;
import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.CashClosure;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Closing of the cash of a courier (D-361): what he should hand over, the closing with the amount really handed over,
 * and the administrator's view and counting. Variance = expected − remitted; a gap above the threshold set by the
 * administrator opens a money case and a debt in the courier's name.
 */
@RestController
@Tag(name = "Cash closure", description = "Closing of the cash collected by a courier (variance, debt, overdue alert)")
public class CashClosureController {

    private final CashClosureService closures;

    public CashClosureController(CashClosureService closures) {
        this.closures = closures;
    }

    public record ExpectedView(UUID courierActorId, BigDecimal expected, String currency, int lines) {
    }

    public record CloseRequest(@NotNull BigDecimal remittedAmount, String note) {
    }

    public record AdminCloseRequest(@NotNull UUID courierActorId, @NotNull BigDecimal remittedAmount, String note) {
    }

    public record ClosureView(UUID id, UUID courierActorId, UUID closedBy, BigDecimal expected, BigDecimal remitted,
                              BigDecimal variance, String currency, String kind, String status, int lines,
                              UUID debtId, String note, Instant createdAt) {
        static ClosureView of(CashClosure c) {
            return new ClosureView(c.id(), c.courierActorId(), c.closedBy(), c.expected(), c.remitted(), c.variance(),
                    c.currency(), c.kind().name(), c.status().name(), c.linesCount(), c.debtId(), c.note(),
                    c.createdAt());
        }
    }

    // ── courier ─────────────────────────────────────────────────────────────

    @Operation(summary = "What I should hand over now",
            description = "Sum of the collected cash (cash deliveries and cash on delivery) not yet closed.")
    @GetMapping("/api/v1/billing/cash-closures/mine/expected")
    @RequirePermission(resource = "wallet", action = "read")
    public Mono<ExpectedView> myExpected(@CurrentUser(required = false) TntSecurityContext ctx) {
        return caller(ctx).flatMap(closures::expected)
                .map(e -> new ExpectedView(e.courierActorId(), e.expected(), e.currency(), e.lines().size()));
    }

    @Operation(summary = "Close my cash",
            description = "409 NOTHING_TO_CLOSE without collected cash. A shortage above the threshold opens a debt "
                    + "in my name and a money case; the difference below it is only noted.")
    @PostMapping("/api/v1/billing/cash-closures")
    @RequirePermission(resource = "payment", action = "process")
    public Mono<ClosureView> close(@Valid @RequestBody CloseRequest body,
                                   @CurrentUser(required = false) TntSecurityContext ctx) {
        return caller(ctx).flatMap(c -> closures.close(ctx.tenantId(), c, body.remittedAmount(), body.note(), c))
                .map(ClosureView::of);
    }

    // ── administrator ───────────────────────────────────────────────────────

    @Operation(summary = "Cash closures, newest first (TNT_ADMIN)", description = "Filter by status NOTED or CASE_OPENED.")
    @GetMapping("/api/v1/admin/cash-closures")
    @RequirePermission(resource = "escrow-admin", action = "read")
    public Flux<ClosureView> list(@RequestParam(required = false) String status,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "20") int size) {
        return closures.list(status, page, size).map(ClosureView::of);
    }

    @Operation(summary = "What a courier should hand over (TNT_ADMIN)")
    @GetMapping("/api/v1/admin/cash-closures/expected")
    @RequirePermission(resource = "escrow-admin", action = "read")
    public Mono<ExpectedView> expected(@RequestParam UUID courierActorId) {
        return closures.expected(courierActorId)
                .map(e -> new ExpectedView(e.courierActorId(), e.expected(), e.currency(), e.lines().size()));
    }

    @Operation(summary = "Close the cash of a courier after counting it (TNT_ADMIN)",
            description = "Same rules as the courier's own closing; the action is journaled.")
    @PostMapping("/api/v1/admin/cash-closures")
    @RequirePermission(resource = "escrow-admin", action = "manage")
    public Mono<ClosureView> adminClose(@Valid @RequestBody AdminCloseRequest body,
                                        @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return closures.closeByStaff(null, admin.userId(), body.courierActorId(), body.remittedAmount(), body.note())
                .map(ClosureView::of);
    }

    private static Mono<UUID> caller(TntSecurityContext ctx) {
        return ctx == null || ctx.userId() == null
                ? Mono.error(new AccessDeniedException("Authentication required")) : Mono.just(ctx.userId());
    }

    @ExceptionHandler(WalletSettlementException.class)
    public Mono<ProblemDetail> onSettlement(WalletSettlementException ex) {
        return Mono.just(MoneyProblems.of(ex));
    }
}
