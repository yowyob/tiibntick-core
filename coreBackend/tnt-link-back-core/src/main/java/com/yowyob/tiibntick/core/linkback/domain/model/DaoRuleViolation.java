package com.yowyob.tiibntick.core.linkback.domain.model;

import java.util.UUID;

/** One rule a job does not meet. {@code blocking} is true when its zone enforces; false means a warning. */
public record DaoRuleViolation(UUID ruleId, UUID zoneId, DaoRuleType type, String value, boolean blocking) {
}
