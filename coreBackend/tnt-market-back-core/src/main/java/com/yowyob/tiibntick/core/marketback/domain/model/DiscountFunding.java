package com.yowyob.tiibntick.core.marketback.domain.model;

/**
 * Who bears the discount of a promo code (D-360): a provider's campaign is at the provider's expense (the commission of
 * the platform is not reduced), a platform campaign at the platform's, as far as its own commission goes.
 */
public enum DiscountFunding {
    NONE, PLATFORM, PROVIDER
}
