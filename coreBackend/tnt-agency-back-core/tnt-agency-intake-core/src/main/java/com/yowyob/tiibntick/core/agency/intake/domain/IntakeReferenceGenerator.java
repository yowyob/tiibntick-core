package com.yowyob.tiibntick.core.agency.intake.domain;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Reference code of a client intake request, {@code REF-yyyyMMdd-XXXXXXXXXX}.
 *
 * <p>The code is the only thing a person needs to read the status of a request, so it must not be guessable: ten
 * characters of a 32-letter alphabet (50 bits) from a {@link SecureRandom}, instead of four digits from a
 * thread-local generator (9 000 values a day: collisions at a hundred requests, and a day's references enumerable
 * in seconds). Audit 2026-12-25, LMA-025.
 */
public final class IntakeReferenceGenerator {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    /** Crockford-like alphabet: no I, L, O, U, nor 0/1 to keep the code readable over the phone. */
    private static final char[] ALPHABET = "23456789ABCDEFGHJKMNPQRSTVWXYZ".toCharArray();
    private static final int LENGTH = 10;
    private static final SecureRandom RANDOM = new SecureRandom();

    private IntakeReferenceGenerator() {}

    public static String generate() {
        String date = LocalDate.now(ZoneOffset.UTC).format(DATE_FMT);
        StringBuilder suffix = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            suffix.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
        }
        return "REF-" + date + "-" + suffix;
    }
}
