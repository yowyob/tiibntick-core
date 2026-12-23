package com.yowyob.tiibntick.core.linkback.domain.model.maas;

/** What an answer of Yowyob Location &amp; Maps may be shared between (D-237). */
public enum MaasCacheScope {
    /** Never kept. */
    NONE,
    /** The same for every caller (tiles, styles, terrain). */
    GLOBAL,
    /** Depends on who asks (a PRIVATE place is shown to its own tenant only): kept per tenant. */
    TENANT
}
