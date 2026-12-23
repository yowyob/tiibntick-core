package com.yowyob.tiibntick.core.linkback.domain.model.maas;

/** Who may call a Yowyob Location &amp; Maps operation through the Core (D-236). */
public enum MaasScope {
    /** Any signed-in user. */
    USER,
    /** Platform administrators only ({@code gofp-admin:manage}). */
    ADMIN
}
