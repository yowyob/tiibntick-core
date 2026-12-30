package com.yowyob.tiibntick.core.auth.application.port.out;

import com.yowyob.tiibntick.core.auth.domain.model.IdentityRules;
import java.util.UUID;
import reactor.core.publisher.Mono;

/** The administrator's identity switches of a tenant. Declared here (L1), implemented by the administration module. */
public interface IIdentityRequirementPolicy {
    Mono<IdentityRules> rulesOf(UUID tenantId);
}
