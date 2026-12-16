package com.yowyob.tiibntick.core.delivery.adapter.in.web;

import com.yowyob.tiibntick.core.delivery.application.port.in.MarketAdminUseCase.Page;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

/** The answer of an administrator's list: the page as the body, the total behind the filters in a header. */
final class AdminPages {

    static final String TOTAL_HEADER = "X-Total-Count";

    private AdminPages() {
    }

    static ResponseEntity<List<Map<String, Object>>> ok(Page page) {
        return ResponseEntity.ok().header(TOTAL_HEADER, String.valueOf(page.total())).body(page.items());
    }
}
