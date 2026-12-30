package com.yowyob.tiibntick.core.billing.wallet.adapter.in.web;

import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import java.net.URI;

/** Problem details of the money routes of wave 4 (closures, cash on delivery, board, statements). */
final class MoneyProblems {

    private MoneyProblems() {
    }

    static ProblemDetail of(WalletSettlementException ex) {
        HttpStatus status = HttpStatus.resolve(ex.getHttpStatus());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status != null ? status : HttpStatus.CONFLICT,
                ex.getMessage());
        pd.setType(URI.create("urn:tiibntick:payment:" + ex.getCode().toLowerCase()));
        pd.setTitle("Money operation refused");
        pd.setProperty("code", ex.getCode());
        return pd;
    }

    static ProblemDetail badRequest(String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        pd.setTitle("Invalid request");
        return pd;
    }
}
