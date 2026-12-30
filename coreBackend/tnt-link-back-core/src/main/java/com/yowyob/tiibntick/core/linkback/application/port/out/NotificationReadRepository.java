package com.yowyob.tiibntick.core.linkback.application.port.out;

import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;

/** Which notifications a person has opened, and when. Link keeps this itself: the notification engine does not. */
public interface NotificationReadRepository {

    /** Marks the notifications read now; those already read keep their first reading time. Returns how many were new. */
    Mono<Long> markRead(String tenantId, String recipientId, Collection<String> notificationIds, Instant now);

    /** The reading time of each of the given notifications this person has read. */
    Mono<Map<String, Instant>> readAt(String recipientId, Collection<String> notificationIds);
}
