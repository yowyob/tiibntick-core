package com.yowyob.tiibntick.core.chat.application.port.out;

import com.yowyob.tiibntick.common.admin.AdminPage;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Read side of the administration: paged, filtered, searchable lists across every context. */
public interface ChatAdminQueryPort {

    /** Filters: status, contextType, contextId, userId (a participant); {@code q} matches the context id, the thread id, a participant id. */
    Mono<AdminPage> conversations(String status, String contextType, UUID contextId, UUID userId, String q,
                                  int page, int size);

    /** Filters: status (OPEN, RESOLVED, DISMISSED), reporterId; {@code q} matches the reason and the message id. */
    Mono<AdminPage> reports(String status, UUID reporterId, String q, int page, int size);

    /** Counters of the whole chat for the administration dashboard. */
    Mono<java.util.Map<String, Object>> stats();
}
