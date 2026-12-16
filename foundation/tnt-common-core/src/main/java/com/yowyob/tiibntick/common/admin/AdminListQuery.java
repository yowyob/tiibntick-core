package com.yowyob.tiibntick.common.admin;

import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A paged, filtered, searchable list for the platform administration, read in plain SQL across every tenant. It holds
 * the three things every administrator's list needs and that are easy to get wrong when written each time: optional
 * equality filters (a {@code null} or blank value adds nothing), a case-insensitive substring search ({@code q}) with
 * {@code %}, {@code _} and the escape character looked for as characters, and the total behind the filters
 * ({@code X-Total-Count}) next to the page.
 *
 * <p>Table, column and order expressions are written by the caller as constants; every value is bound, never
 * concatenated. Rows come back as {@code snake_case} maps keyed by the select aliases.
 */
public final class AdminListQuery {

    /** Largest page an administrator's list serves. */
    public static final int MAX_PAGE_SIZE = 100;

    private final String select;
    private final String from;
    private final List<String> columns;
    private final String order;
    private final List<String> clauses = new ArrayList<>();
    private final Map<String, Object> values = new LinkedHashMap<>();

    private AdminListQuery(String select, String from, List<String> columns, String order) {
        this.select = select;
        this.from = from;
        this.columns = List.copyOf(columns);
        this.order = order;
    }

    /**
     * @param select  the select list, aliases included (e.g. {@code "a.id, a.name AS name"})
     * @param from    the table and joins (e.g. {@code "agency_org.agencies a"})
     * @param columns the aliases read back from every row, in the order they appear in the JSON
     * @param order   the {@code ORDER BY} expression (always end with a unique column so pages never overlap)
     */
    public static AdminListQuery of(String select, String from, List<String> columns, String order) {
        return new AdminListQuery(select, from, columns, order);
    }

    /** {@code column = :param} when the value is present; a string is trimmed. */
    public AdminListQuery eq(String column, String param, Object value) {
        if (value != null && !(value instanceof String s && s.isBlank())) {
            clauses.add(column + " = :" + param);
            values.put(param, value instanceof String s ? s.trim() : value);
        }
        return this;
    }

    /** {@code column = :param} for a boolean flag when present. */
    public AdminListQuery flag(String column, String param, Boolean value) {
        return eq(column, param, value);
    }

    /** A clause written by the caller that needs one bound value ({@code :param}); nothing is added when the value is absent. */
    public AdminListQuery raw(String clause, String param, Object value) {
        if (value != null && !(value instanceof String s && s.isBlank())) {
            clauses.add(clause);
            values.put(param, value instanceof String s ? s.trim() : value);
        }
        return this;
    }

    /** A fixed clause written by the caller, with no value to bind. */
    public AdminListQuery raw(String clause) {
        clauses.add(clause);
        return this;
    }

    /**
     * Case-insensitive substring search of {@code q} in any of the given SQL expressions (columns or
     * {@code COALESCE(...)}). No text, no restriction.
     */
    public AdminListQuery search(String q, String... expressions) {
        String pattern = likePattern(q);
        if (pattern == null) {
            return this;
        }
        List<String> any = new ArrayList<>();
        for (String e : expressions) {
            any.add("lower(" + e + ") LIKE :q ESCAPE '\\'");
        }
        clauses.add("(" + String.join(" OR ", any) + ")");
        values.put("q", pattern);
        return this;
    }

    /** The {@code LIKE} pattern of a search text: lower case, wildcards escaped; {@code null} for no text. */
    public static String likePattern(String q) {
        if (q == null || q.isBlank()) {
            return null;
        }
        return "%" + q.trim().toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%")
                .replace("_", "\\_") + "%";
    }

    /** The page size actually served: at least 1, at most {@link #MAX_PAGE_SIZE}. */
    public static int clampSize(int size) {
        return Math.max(1, Math.min(size, MAX_PAGE_SIZE));
    }

    /** The row offset of a zero-based page; a negative page is the first. */
    public static long offset(int page, int size) {
        return (long) Math.max(0, page) * clampSize(size);
    }

    public String where() {
        return clauses.isEmpty() ? "" : " WHERE " + String.join(" AND ", clauses);
    }

    public String pageSql(int size, int page) {
        return "SELECT " + select + " FROM " + from + where() + " ORDER BY " + order + " LIMIT " + clampSize(size)
                + " OFFSET " + offset(page, size);
    }

    public String countSql() {
        return "SELECT COUNT(*) AS n FROM " + from + where();
    }

    public Map<String, Object> params() {
        return Map.copyOf(values);
    }

    public List<String> columns() {
        return columns;
    }

    /** Runs the page and the count and joins them. */
    public Mono<AdminPage> execute(DatabaseClient db, int page, int size) {
        DatabaseClient.GenericExecuteSpec rows = db.sql(pageSql(size, page));
        DatabaseClient.GenericExecuteSpec count = db.sql(countSql());
        for (var e : values.entrySet()) {
            rows = rows.bind(e.getKey(), e.getValue());
            count = count.bind(e.getKey(), e.getValue());
        }
        Mono<List<Map<String, Object>>> items = rows.map((row, md) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            for (String c : columns) {
                m.put(c, row.get(c));
            }
            return m;
        }).all().collectList();
        Mono<Long> total = count.map((row, md) -> ((Number) row.get("n")).longValue()).one();
        return Mono.zip(items, total).map(t -> new AdminPage(t.getT1(), t.getT2()));
    }
}
