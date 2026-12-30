package com.yowyob.tiibntick.core.auth.domain.model;

/** What a person is about to do that may need a verified identity. */
public enum IdentityScope {
    DELIVERY, WITHDRAWAL, RELAY_OPS,
    /** D-368: a parcel declared above the threshold of the administrator (no switch: the threshold decides). */
    DECLARED_VALUE
}
