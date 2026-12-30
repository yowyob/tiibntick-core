package com.yowyob.tiibntick.core.accounting.adapter.in.web;

import com.yowyob.tiibntick.core.accounting.application.service.AccountingApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.test.StepVerifier;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

/** The local statements answer 410 and never read the balances nothing feeds any more (BIL-014, D-118). */
class RetiredLocalLedgerTest {

    @Test
    void localStatementsAnswerGoneAndTouchNothing() {
        AccountingApplicationService service = mock(AccountingApplicationService.class);
        AccountingReportController controller = new AccountingReportController(service);

        StepVerifier.create(controller.retiredStatements(null, "2026-12"))
                .expectErrorSatisfies(e -> {
                    assertThat(e).isInstanceOf(ResponseStatusException.class);
                    assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.GONE);
                    assertThat(((ResponseStatusException) e).getReason()).startsWith("ACCOUNTING_STATEMENTS_RETIRED");
                })
                .verify();
        verifyNoInteractions(service);
    }

    @Test
    void theThreeStatementRoutesAreStillMapped() throws Exception {
        Method m = AccountingReportController.class.getMethod("retiredStatements",
                com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity.class, String.class);
        String[] paths = m.getAnnotation(org.springframework.web.bind.annotation.GetMapping.class).value();
        assertThat(Arrays.asList(paths)).containsExactlyInAnyOrder("/trial-balance", "/income-statement", "/balance-sheet");
    }

    @Test
    void theLedgerServiceNoLongerExposesTheDeadWritePath() {
        assertThat(Arrays.stream(AccountingApplicationService.class.getDeclaredMethods()).map(Method::getName))
                .doesNotContain("postJournalEntry", "updateAccountBalances", "getTrialBalance", "getFinancialStatement");
    }
}
