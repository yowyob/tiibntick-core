package com.yowyob.tiibntick.common.logging;

/**
 * Single masking point of personal data written to the operation logs (audit MET-012 / SEC-021).
 * <p>
 * Logs are kept for weeks and read by operators without any per-person access policy, so they must
 * never carry an e-mail address, a phone number, a free-text reason or a tracking code (which opens the
 * public tracking page). Prefer logging an internal identifier; when a value must be recognisable, use
 * one of these helpers. All methods are null-safe and never throw.
 */
public final class LogMasking {

    /** Placeholder for an absent value. */
    public static final String ABSENT = "-";

    private LogMasking() {
    }

    /**
     * {@code awa.nkoulou@yowyob.com} → {@code a***@yowyob.com}. A value without an {@code @} is masked
     * entirely ({@code ***}).
     */
    public static String email(final String email) {
        if (email == null || email.isBlank()) {
            return ABSENT;
        }
        final String value = email.trim();
        final int at = value.lastIndexOf('@');
        if (at <= 0 || at == value.length() - 1) {
            return "***";
        }
        return value.charAt(0) + "***" + value.substring(at);
    }

    /** {@code +237 6 55 44 33 22} → {@code +2376*****22}: keeps the first four and last two digits only. */
    public static String phone(final String phone) {
        if (phone == null || phone.isBlank()) {
            return ABSENT;
        }
        final String compact = phone.replaceAll("[\\s.\\-()]", "");
        if (compact.length() <= 6) {
            return "***";
        }
        final StringBuilder sb = new StringBuilder(compact.length());
        sb.append(compact, 0, 4);
        for (int i = 4; i < compact.length() - 2; i++) {
            sb.append('*');
        }
        sb.append(compact.substring(compact.length() - 2));
        return sb.toString();
    }

    /**
     * Free text typed by a person (a reason, a comment): only its length is logged, never its content.
     *
     * @return {@code text(12 chars)}, or {@code -} when absent
     */
    public static String freeText(final String text) {
        if (text == null || text.isBlank()) {
            return ABSENT;
        }
        return "text(" + text.strip().length() + " chars)";
    }

    /** A tracking code gives access to the public tracking page: keeps the first two characters only. */
    public static String trackingCode(final String code) {
        if (code == null || code.isBlank()) {
            return ABSENT;
        }
        final String value = code.trim();
        return value.length() <= 4 ? "***" : value.substring(0, 2) + "***";
    }

    /** Anything that looks like an e-mail address inside a text (an error body, for instance) is masked. */
    public static String scrubEmails(final String text) {
        if (text == null) {
            return null;
        }
        return text.replaceAll("([A-Za-z0-9._%+\\-])[A-Za-z0-9._%+\\-]*@([A-Za-z0-9.\\-]+\\.[A-Za-z]{2,})", "$1***@$2");
    }
}
