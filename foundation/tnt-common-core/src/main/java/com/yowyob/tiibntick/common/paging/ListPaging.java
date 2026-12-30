package com.yowyob.tiibntick.common.paging;

import reactor.core.publisher.Flux;

import java.util.List;

/**
 * The one rule for a list that a client can grow without bound (audit 2026-12-25, SEC-014 / REA-017): every list route
 * serves a window of at most {@link #MAX_LIMIT} rows, {@link #DEFAULT_LIMIT} when the caller says nothing, starting at
 * {@code offset}. The same helper is used by the global safety net ({@link BoundedListAspect}) and by routes that
 * push the window down to SQL, so the numbers are never repeated.
 *
 * <p>The query parameters are {@code limit} and {@code offset}. A missing, non-numeric or non-positive {@code limit}
 * gives the default; a {@code limit} above the maximum is lowered to it; a negative {@code offset} is the start.
 */
public final class ListPaging {

    /** Rows served when the caller sends no {@code limit}. */
    public static final int DEFAULT_LIMIT = 100;
    /** Largest window a list route serves. */
    public static final int MAX_LIMIT = 200;

    public static final String LIMIT_PARAM = "limit";
    public static final String OFFSET_PARAM = "offset";

    /** Response headers that tell the client which window it got and whether rows remain after it. */
    public static final String HEADER_LIMIT = "X-Page-Limit";
    public static final String HEADER_OFFSET = "X-Page-Offset";
    public static final String HEADER_HAS_MORE = "X-Has-More";

    private ListPaging() {
    }

    /** A window of a list: {@code limit} rows after skipping {@code offset}. */
    public record Window(int limit, long offset) {

        public static Window defaults() {
            return new Window(DEFAULT_LIMIT, 0);
        }

        /** The SQL {@code LIMIT} that also tells whether more rows exist: one more than the window. */
        public int probeLimit() {
            return limit + 1;
        }
    }

    /** The window of raw {@code limit}/{@code offset} request values (any of them may be absent or malformed). */
    public static Window window(String rawLimit, String rawOffset) {
        return new Window(clampLimit(parse(rawLimit)), clampOffset(parse(rawOffset)));
    }

    public static Window of(Integer limit, Integer offset) {
        return new Window(clampLimit(limit == null ? null : limit.longValue()),
                clampOffset(offset == null ? null : offset.longValue()));
    }

    /** At least 1, at most {@link #MAX_LIMIT}; {@link #DEFAULT_LIMIT} when absent or not positive. */
    public static int clampLimit(Long limit) {
        if (limit == null || limit < 1) {
            return DEFAULT_LIMIT;
        }
        return (int) Math.min(limit, MAX_LIMIT);
    }

    public static long clampOffset(Long offset) {
        return offset == null || offset < 0 ? 0 : offset;
    }

    /**
     * The window of a stream, plus one probe row to learn whether more exist (the probe is cut off by
     * {@link #page(List, Window)}). The order of the source decides which rows are in the window: sources must be
     * ordered on a unique key for pages not to overlap.
     */
    public static <T> Flux<T> probe(Flux<T> source, Window window) {
        return source.skip(window.offset()).take(window.probeLimit());
    }

    /** The rows to serve out of a probed list, and whether the probe row showed that more remain. */
    public static <T> Page<T> page(List<T> probed, Window window) {
        boolean more = probed.size() > window.limit();
        return new Page<>(more ? probed.subList(0, window.limit()) : probed, window, more);
    }

    /** A served window. */
    public record Page<T>(List<T> items, Window window, boolean hasMore) {
    }

    private static Long parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
