package com.yowyob.tiibntick.core.auth.application.port.out;

import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * The version of the terms of use that people of a tenant must have accepted before a sensitive action (D-377).
 * Empty when the administrator has published none: nothing is then asked. Implemented in {@code tnt-administration-core}.
 */
public interface ITermsPolicy {

    Mono<String> currentVersion(UUID tenantId);
}
