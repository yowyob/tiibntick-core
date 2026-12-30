package com.yowyob.tiibntick.core.auth.application.port.out;

import com.yowyob.tiibntick.core.auth.domain.model.MoneyRules;
import java.util.UUID;
import reactor.core.publisher.Mono;

/** The money rules chosen by the administrator of a tenant (never errors: defaults when unreadable). */
public interface IMoneyRulesPolicy {

    Mono<MoneyRules> rulesOf(UUID tenantId);
}
