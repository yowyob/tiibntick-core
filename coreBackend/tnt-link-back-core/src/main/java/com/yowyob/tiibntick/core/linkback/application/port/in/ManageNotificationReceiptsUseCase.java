package com.yowyob.tiibntick.core.linkback.application.port.in;

import com.yowyob.tiibntick.core.notify.domain.model.Notification;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;

/** A person's notifications with what they have read: the read mark is theirs alone. */
public interface ManageNotificationReceiptsUseCase {

    record Receipt(Notification notification, Instant readAt) {
        public boolean read() {
            return readAt != null;
        }
    }

    /** Newest first; {@code unreadOnly} keeps only those not opened yet. */
    Flux<Receipt> inbox(String tenantId, String recipientId, boolean unreadOnly);

    Mono<Long> unreadCount(String tenantId, String recipientId);

    /** Marks one of the person's own notifications read; fails with 404 when it is not theirs. */
    Mono<Receipt> markRead(String tenantId, String recipientId, String notificationId);

    /** Marks every unread notification of the person read; returns how many. */
    Mono<Long> markAllRead(String tenantId, String recipientId);

    /** Marks the given ones read; ids that are not the person's are ignored. */
    Mono<Long> markManyRead(String tenantId, String recipientId, List<String> notificationIds);
}
