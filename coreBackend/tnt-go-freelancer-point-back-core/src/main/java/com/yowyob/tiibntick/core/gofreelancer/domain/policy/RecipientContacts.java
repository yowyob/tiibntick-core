package com.yowyob.tiibntick.core.gofreelancer.domain.policy;

import java.util.regex.Pattern;

/**
 * The contacts typed for a recipient (D-314): what a valid e-mail and a valid phone number are, and how two phone
 * numbers are told to be the same person's ("+237 6 99 12 34 56" and "699123456").
 */
public final class RecipientContacts {

    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    private RecipientContacts() {
    }

    /** The e-mail stripped, or {@code null} when absent or not shaped like an address. */
    public static String email(String raw) {
        if (raw == null) {
            return null;
        }
        String v = raw.strip();
        return v.length() > 254 || !EMAIL.matcher(v).matches() ? null : v;
    }

    /** The digits of a phone number; {@code null} when fewer than 8 or more than 15 (not a phone number). */
    public static String digits(String raw) {
        if (raw == null) {
            return null;
        }
        String d = raw.replaceAll("\\D", "");
        return d.length() < 8 || d.length() > 15 ? null : d;
    }

    /** A phone number the platform can send an SMS to: 8 to 15 digits, optional leading +. */
    public static boolean validPhone(String raw) {
        return raw != null && digits(raw) != null && raw.strip().matches("\\+?[\\d\\s().-]+");
    }

    /** The phone as typed, stripped, or {@code null} when it is not a phone number. */
    public static String phone(String raw) {
        return validPhone(raw) ? raw.strip() : null;
    }

    /**
     * The last nine digits: national and international forms of one number share them ("237699123456" and
     * "699123456"), which is how an account is matched to the phone typed for a recipient.
     */
    public static String last9(String raw) {
        String d = digits(raw);
        return d == null ? null : d.substring(Math.max(0, d.length() - 9));
    }

    /** {@code "Awa Mballa"} → {@code "Awa M."}: what a search shows of a person who is not the caller. */
    public static String shortName(String first, String last) {
        String f = first == null ? "" : first.strip();
        String l = last == null ? "" : last.strip();
        String initial = l.isEmpty() ? "" : " " + l.substring(0, 1).toUpperCase() + ".";
        String name = (f + initial).strip();
        return name.isEmpty() ? "TiiBnTick" : name;
    }

    /** {@code a***@example.org}: enough to recognise the address, not to use it. */
    public static String maskEmail(String email) {
        if (email == null || email.isBlank()) {
            return "-";
        }
        String e = email.strip();
        int at = e.indexOf('@');
        return at <= 0 ? "***" : e.charAt(0) + "***" + e.substring(at);
    }

    /** {@code ***3456}: the last four digits only. */
    public static String maskPhone(String phone) {
        String digits = phone == null ? "" : phone.replaceAll("\\D", "");
        return digits.length() < 4 ? (digits.isEmpty() ? "-" : "***") : "***" + digits.substring(digits.length() - 4);
    }
}
