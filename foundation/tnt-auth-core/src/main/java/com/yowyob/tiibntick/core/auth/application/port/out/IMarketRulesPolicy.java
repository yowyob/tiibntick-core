package com.yowyob.tiibntick.core.auth.application.port.out;

import com.yowyob.tiibntick.core.auth.domain.model.MarketRules;
import java.util.UUID;
import reactor.core.publisher.Mono;

/** The Market rules chosen by the administrator of a tenant (never errors: defaults when unreadable). */
public interface IMarketRulesPolicy {

    Mono<MarketRules> rulesOf(UUID tenantId);
}
