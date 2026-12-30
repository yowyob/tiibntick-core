package com.yowyob.tiibntick.core.agency.org.hubops.domain.support;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Generates parcel tracking codes ({@code TRK-YYYYMMDD-XXXXXXXX}).
 *
 * <p>Audit 2026-12-25 (REA-010): the code was a 4-digit number from a predictable generator (9 000 values a day, so
 * two parcels of one day collided and anyone could guess one). It is now 8 characters from a 32-letter alphabet
 * without look-alike characters (about 10^12 values) drawn from {@link SecureRandom}; the table also carries a
 * unique index per tenant (changeset 009).
 */
public final class TrackingCodeGenerator {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    /** No 0/O, 1/I/L: a code is read aloud and typed at a counter. */
    private static final char[] ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ".toCharArray();
    static final int SUFFIX_LENGTH = 8;
    private static final SecureRandom RANDOM = new SecureRandom();

    private TrackingCodeGenerator() {}

    public static String generate() {
        String date = LocalDate.now(ZoneOffset.UTC).format(DATE_FMT);
        StringBuilder suffix = new StringBuilder(SUFFIX_LENGTH);
        for (int i = 0; i < SUFFIX_LENGTH; i++) {
            suffix.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
        }
        return "TRK-" + date + "-" + suffix;
    }
}
