package com.yowyob.tiibntick.core.linkback.domain.model;

import java.time.Instant;
import java.util.Set;

/**
 * What is known about a job when rules are checked. A null part is "not said": a rule about it is not applied
 * (it cannot be proved broken), never guessed.
 *
 * @param vehicleType    the vehicle asked for or used, upper case
 * @param weightKg       the parcel's weight
 * @param at             when the job is to be carried (the publication time when nothing else is known)
 * @param certifications the carrier's certifications, null while the carrier is not known yet
 */
public record DaoRuleContext(String vehicleType, Double weightKg, Instant at, Set<String> certifications) {
}
