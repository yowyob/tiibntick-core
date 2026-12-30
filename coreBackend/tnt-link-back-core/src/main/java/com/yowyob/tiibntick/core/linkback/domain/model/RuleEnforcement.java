package com.yowyob.tiibntick.core.linkback.domain.model;

/** What a zone does when a rule is broken: WARN tells the person, ENFORCE refuses. Zones start on WARN. */
public enum RuleEnforcement {
    WARN,
    ENFORCE
}
