package com.yowyob.tiibntick.core.marketback.domain.exception;

/** The promo code typed at the order cannot be used (unknown, not active, exhausted, already used, not covering the order). */
public class InvalidPromoCodeException extends MarketDomainException {

    public InvalidPromoCodeException(String message) {
        super(message);
    }
}
