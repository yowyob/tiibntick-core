package com.yowyob.tiibntick.core.linkback.domain.exception;

import com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleViolation;

import java.util.List;

/** A zone that enforces its rules refused a job: answered with 422 and the rules that were not met. */
public class DaoRuleViolationException extends RuntimeException {

    private final transient List<DaoRuleViolation> violations;

    public DaoRuleViolationException(List<DaoRuleViolation> violations) {
        super("The job does not meet the rules of the zone");
        this.violations = List.copyOf(violations);
    }

    public List<DaoRuleViolation> violations() {
        return violations;
    }
}
