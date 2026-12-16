package com.yowyob.tiibntick.common.admin;

import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

/** One page of an administrator's list: the rows, and the total behind the filters. */
public record AdminPage(List<Map<String, Object>> items, long total) {

    /** Header that carries {@link #total()}. */
    public static final String TOTAL_HEADER = "X-Total-Count";

    /** The rows as the body, the total in {@value #TOTAL_HEADER}. */
    public ResponseEntity<List<Map<String, Object>>> toResponse() {
        return ResponseEntity.ok().header(TOTAL_HEADER, String.valueOf(total)).body(items);
    }
}
