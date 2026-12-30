package com.yowyob.tiibntick.core.linkback.domain.model;

import com.yowyob.tiibntick.core.linkback.domain.exception.DaoZoneDomainException;

import java.time.LocalTime;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The kinds of rule a zone can vote for. Each has a value whose shape is checked when the proposal is made, so a
 * rule that could never be applied is not put to a vote.
 */
public enum DaoRuleType {
    /** Comma list of vehicle types that may carry in the zone, e.g. {@code MOTORCYCLE,BICYCLE}. */
    ALLOWED_VEHICLE_TYPES,
    /** Heaviest parcel, in kilograms, e.g. {@code 25}. */
    MAX_WEIGHT_KG,
    /** Hours of the day (zone time) when carrying is allowed, {@code HH:mm-HH:mm}; may cross midnight. */
    ALLOWED_HOURS,
    /** A certification the carrier must hold, e.g. {@code FOOD_HANDLING}. */
    REQUIRED_CERTIFICATION,
    /** Parcel pooling: the farthest detour, in kilometres, a courier may be asked to make (a parameter, not a prohibition). */
    POOLING_MAX_DETOUR_KM,
    /** Parcel pooling: the largest detour as a percentage of the courier's own route. */
    POOLING_MAX_DETOUR_PERCENT,
    /** Parcel pooling: how long a suggestion waits for both answers, in minutes. */
    POOLING_VALIDITY_MINUTES;

    /** True for the rules that set a number pooling uses instead of forbidding something. */
    public boolean isParameter() {
        return this == POOLING_MAX_DETOUR_KM || this == POOLING_MAX_DETOUR_PERCENT || this == POOLING_VALIDITY_MINUTES;
    }

    /** The value in its normal form, or {@link DaoZoneDomainException} when it does not fit the type. */
    public String normalise(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new DaoZoneDomainException("A " + name() + " rule needs a value");
        }
        String value = raw.trim();
        switch (this) {
            case ALLOWED_VEHICLE_TYPES -> {
                Set<String> types = Arrays.stream(value.split(",")).map(String::trim).filter(s -> !s.isEmpty())
                        .map(s -> s.toUpperCase(Locale.ROOT)).collect(Collectors.toCollection(java.util.TreeSet::new));
                if (types.isEmpty() || types.stream().anyMatch(t -> !t.matches("[A-Z_]{2,30}"))) {
                    throw new DaoZoneDomainException("Vehicle types must be words such as MOTORCYCLE,BICYCLE");
                }
                return String.join(",", types);
            }
            case MAX_WEIGHT_KG -> {
                try {
                    double kg = Double.parseDouble(value);
                    if (!(kg > 0) || kg > 10_000) {
                        throw new NumberFormatException();
                    }
                    return kg == Math.rint(kg) ? String.valueOf((long) kg) : String.valueOf(kg);
                } catch (NumberFormatException e) {
                    throw new DaoZoneDomainException("A maximum weight must be a number of kilograms above 0");
                }
            }
            case ALLOWED_HOURS -> {
                String[] parts = value.split("-");
                try {
                    if (parts.length != 2) {
                        throw new IllegalArgumentException();
                    }
                    LocalTime from = LocalTime.parse(parts[0].trim());
                    LocalTime to = LocalTime.parse(parts[1].trim());
                    if (from.equals(to)) {
                        throw new IllegalArgumentException();
                    }
                    return from + "-" + to;
                } catch (RuntimeException e) {
                    throw new DaoZoneDomainException("Allowed hours must look like 06:00-20:00");
                }
            }
            case REQUIRED_CERTIFICATION -> {
                String cert = value.toUpperCase(Locale.ROOT);
                if (!cert.matches("[A-Z0-9_]{2,40}")) {
                    throw new DaoZoneDomainException("A certification is a word such as FOOD_HANDLING");
                }
                return cert;
            }
            case POOLING_MAX_DETOUR_KM, POOLING_MAX_DETOUR_PERCENT, POOLING_VALIDITY_MINUTES -> {
                double max = this == POOLING_MAX_DETOUR_KM ? 50 : this == POOLING_MAX_DETOUR_PERCENT ? 100 : 240;
                double min = this == POOLING_VALIDITY_MINUTES ? 5 : 0.1;
                try {
                    double n = Double.parseDouble(value);
                    if (!(n >= min) || n > max) {
                        throw new NumberFormatException();
                    }
                    return n == Math.rint(n) ? String.valueOf((long) n) : String.valueOf(n);
                } catch (NumberFormatException e) {
                    throw new DaoZoneDomainException(name() + " must be a number from " + min + " to " + max);
                }
            }
            default -> throw new IllegalStateException();
        }
    }
}
