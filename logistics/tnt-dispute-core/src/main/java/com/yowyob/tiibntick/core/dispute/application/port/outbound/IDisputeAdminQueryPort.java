package com.yowyob.tiibntick.core.dispute.application.port.outbound;

import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/** Cross-tenant read of the disputes for the platform administrators. */
public interface IDisputeAdminQueryPort {

    /** One page: the rows (snake_case keys) and the total behind the filters. */
    record Page(List<Map<String, Object>> items, long total) {
    }

    Mono<Page> list(String status, String priority, String category, String tenantId, String q, int limit,
                    long offset);
}
