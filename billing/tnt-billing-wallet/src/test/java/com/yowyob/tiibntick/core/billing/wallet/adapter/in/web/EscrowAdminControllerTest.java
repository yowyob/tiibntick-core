package com.yowyob.tiibntick.core.billing.wallet.adapter.in.web;

import com.yowyob.tiibntick.core.billing.wallet.application.service.EscrowAdminService;
import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/** Found live on 2026-12-14: an unknown escrow answered 500; a refused settlement must keep its own status. */
class EscrowAdminControllerTest {

    private final EscrowAdminController controller = new EscrowAdminController(mock(EscrowAdminService.class),
            mock(com.yowyob.tiibntick.core.billing.wallet.application.service.WalletExceptionService.class));

    @Test
    void aRefusedSettlementKeepsItsStatusAndCode() {
        ProblemDetail notFound = controller.onSettlement(new WalletSettlementException("ESCROW_NOT_FOUND", 404, "none")).block();
        assertThat(notFound.getStatus()).isEqualTo(404);
        assertThat(notFound.getProperties()).containsEntry("code", "ESCROW_NOT_FOUND");
        ProblemDetail settled = controller.onSettlement(new WalletSettlementException("ESCROW_ALREADY_SETTLED", 409, "done")).block();
        assertThat(settled.getStatus()).isEqualTo(409);
        ProblemDetail odd = controller.onSettlement(new WalletSettlementException("X", 799, "odd")).block();
        assertThat(odd.getStatus()).isEqualTo(409); // an unknown status falls back to a conflict
    }
}
