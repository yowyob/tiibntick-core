package com.yowyob.tiibntick.core.auth.application.port.out;

import com.yowyob.tiibntick.core.auth.domain.model.HandoverCodeRules;
import java.util.UUID;
import reactor.core.publisher.Mono;

/** The handover-code limits chosen by the administrator of a tenant (never errors: defaults when unreadable). */
public interface IHandoverCodePolicy {

    Mono<HandoverCodeRules> rulesOf(UUID tenantId);
}
