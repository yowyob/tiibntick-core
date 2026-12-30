package com.yowyob.tiibntick.core.marketback.adapter.in.web;

import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import com.yowyob.tiibntick.core.marketback.domain.exception.InvalidClientException;
import com.yowyob.tiibntick.core.marketback.domain.exception.InvalidPromoCodeException;
import com.yowyob.tiibntick.core.marketback.domain.exception.ListingNotFoundException;
import com.yowyob.tiibntick.core.marketback.domain.exception.MarketDomainException;
import com.yowyob.tiibntick.core.marketback.domain.exception.MarketOrderNotFoundException;
import com.yowyob.tiibntick.core.marketback.domain.exception.QuoteRequestNotFoundException;
import com.yowyob.tiibntick.core.marketback.domain.exception.ServiceOfferNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Answers of the Market routes (D-372): a rule of the business that refuses an action is a 409 (422 for a promo code
 * that cannot be used), an unknown resource a 404, a Kernel refusal of a money movement the status the wallet gives it.
 * Without it these errors were plain 500s.
 */
@Slf4j
@RestControllerAdvice(basePackages = "com.yowyob.tiibntick.core.marketback.adapter.in.web")
public class MarketExceptionHandler {

    @ExceptionHandler({MarketOrderNotFoundException.class, ServiceOfferNotFoundException.class,
            QuoteRequestNotFoundException.class, ListingNotFoundException.class})
    public ProblemDetail notFound(MarketDomainException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(InvalidPromoCodeException.class)
    public ProblemDetail promo(InvalidPromoCodeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }

    @ExceptionHandler(InvalidClientException.class)
    public ProblemDetail client(InvalidClientException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }

    @ExceptionHandler(MarketDomainException.class)
    public ProblemDetail conflict(MarketDomainException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(WalletSettlementException.class)
    public ProblemDetail wallet(WalletSettlementException ex) {
        log.warn("Market money movement refused: {} {}", ex.getCode(), ex.getMessage());
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.valueOf(ex.getHttpStatus()), ex.getMessage());
        pd.setProperty("code", ex.getCode());
        return pd;
    }
}
