package com.yowyob.tiibntick.core.notify.application.service.engine;

import java.util.List;

/**
 * One line of the rules catalogue. {@code eventKey} is a template key or a prefix ending with {@code *}
 * ({@code notify.gofp.chat.*}); the exact key wins over a prefix, the longest prefix over a shorter one. Empty
 * overrides leave the caller's choice untouched.
 *
 * @param kind          replaces the kind the caller asked for (LIVE, INFO, IMPORTANT, CRITICAL, SECRET), may be null
 * @param channels      replaces the channels of the kind (Kernel channel names), empty = those of the kind
 * @param bypassQuiet   passes the quiet hours, the hourly cap and the grouping like a critical message does
 * @param dedupeSeconds replaces the global de-duplication window, null = the global one
 */
public record NotifyRule(String eventKey, boolean enabled, String kind, List<String> channels, boolean bypassQuiet,
                         Integer dedupeSeconds, String description) {

    public boolean matches(String templateKey) {
        if (templateKey == null) {
            return false;
        }
        return eventKey.endsWith("*") ? templateKey.startsWith(eventKey.substring(0, eventKey.length() - 1))
                : eventKey.equals(templateKey);
    }

    /** How specific the match is: an exact key beats every prefix, a longer prefix beats a shorter one. */
    public int specificity() {
        return eventKey.endsWith("*") ? eventKey.length() - 1 : Integer.MAX_VALUE;
    }
}
