package com.yowyob.tiibntick.core.marketback.application.port.in.query;

/** Order of an offer search (D-383): ties are always broken the same way, so a page never shows an offer twice. */
public enum OfferSort {
    /** Cheapest first (default). */
    PRICE_ASC,
    PRICE_DESC,
    /** Best rated first, then most reviewed, then cheapest. */
    RATING_DESC
}
