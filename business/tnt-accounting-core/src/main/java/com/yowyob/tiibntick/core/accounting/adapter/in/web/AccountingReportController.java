package com.yowyob.tiibntick.core.accounting.adapter.in.web;

import com.yowyob.tiibntick.core.accounting.adapter.in.web.dto.response.FinancialStatementResponse;
import com.yowyob.tiibntick.core.accounting.application.service.AccountingApplicationService;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * REST controller for financial reporting (trial balance, P&amp;L, balance sheet).
 * Base path: /api/accounting/reports
 * Author: MANFOUO Braun
 */
@RestController
@RequestMapping("/api/accounting/reports")
public class AccountingReportController {

    static final String STATEMENTS_RETIRED = "ACCOUNTING_STATEMENTS_RETIRED: the local statements are no longer served; "
            + "the books and their statements are in the Kernel accounting service";

    private final AccountingApplicationService service;

    public AccountingReportController(AccountingApplicationService service) {
        this.service = service;
    }

    /**
     * The local statements were fed by running balances that nothing writes any more (D-118: the books are in
     * the Kernel accounting service), so they answered stale figures without warning. They are retired with a 410
     * that points to the Kernel (audit BIL-014); the period close stays.
     */
    @GetMapping({"/trial-balance", "/income-statement", "/balance-sheet"})
    @PreAuthorize("hasAuthority('accounting:read')")
    public Mono<ResponseEntity<FinancialStatementResponse>> retiredStatements(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestParam(required = false) String period) {
        return Mono.error(new ResponseStatusException(HttpStatus.GONE, STATEMENTS_RETIRED));
    }

    @PostMapping("/periods/{year}/{month}/close")
    @PreAuthorize("hasAuthority('accounting:admin')")
    public Mono<ResponseEntity<Void>> closePeriod(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestHeader("X-User-Id") String userId,
            @PathVariable int year,
            @PathVariable int month) {
        return service.closePeriod(currentUser.tenantId(), year, month, userId)
                .thenReturn(ResponseEntity.noContent().build());
    }
}
