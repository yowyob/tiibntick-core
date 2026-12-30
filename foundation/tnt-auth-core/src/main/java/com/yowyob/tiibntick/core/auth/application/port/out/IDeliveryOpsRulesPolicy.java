package com.yowyob.tiibntick.core.auth.application.port.out;

import com.yowyob.tiibntick.core.auth.domain.model.DeliveryOpsRules;
import java.util.UUID;
import reactor.core.publisher.Mono;

/**
 * The delivery operating rules of a tenant (proof, matching cap, indemnity ceiling, identity threshold). Declared here
 * (L1), implemented by the administration module. Never errors: defaults when unreadable.
 */
public interface IDeliveryOpsRulesPolicy {
    Mono<DeliveryOpsRules> deliveryOpsRulesOf(UUID tenantId);
}
