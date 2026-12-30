package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.linkback.application.port.in.ManageNotificationReceiptsUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryLinkNotificationsUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.NotificationReadRepository;
import com.yowyob.tiibntick.core.notify.domain.model.Notification;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotificationReceiptService implements ManageNotificationReceiptsUseCase {

    private final QueryLinkNotificationsUseCase notifications;
    private final NotificationReadRepository reads;

    @Override
    public Flux<Receipt> inbox(String tenantId, String recipientId, boolean unreadOnly) {
        return notifications.forRecipient(tenantId, recipientId).collectList()
                .flatMap(list -> reads.readAt(recipientId, list.stream().map(n -> n.getId().value()).toList())
                        .map(readAt -> list.stream()
                                .sorted(Comparator.comparing(Notification::getCreatedAt,
                                        Comparator.nullsLast(Comparator.reverseOrder())))
                                .map(n -> new Receipt(n, readAt.get(n.getId().value())))
                                .filter(r -> !unreadOnly || !r.read())
                                .toList()))
                .flatMapMany(Flux::fromIterable);
    }

    @Override
    public Mono<Long> unreadCount(String tenantId, String recipientId) {
        return inbox(tenantId, recipientId, true).count();
    }

    @Override
    public Mono<Receipt> markRead(String tenantId, String recipientId, String notificationId) {
        return inbox(tenantId, recipientId, false)
                .filter(r -> r.notification().getId().value().equals(notificationId))
                .next()
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found")))
                .flatMap(r -> {
                    Instant now = Instant.now();
                    return reads.markRead(tenantId, recipientId, List.of(notificationId), now)
                            .then(reads.readAt(recipientId, List.of(notificationId)))
                            .map(m -> new Receipt(r.notification(), m.get(notificationId)));
                });
    }

    @Override
    public Mono<Long> markAllRead(String tenantId, String recipientId) {
        return inbox(tenantId, recipientId, true).map(r -> r.notification().getId().value()).collectList()
                .flatMap(ids -> ids.isEmpty() ? Mono.just(0L) : reads.markRead(tenantId, recipientId, ids, Instant.now()));
    }

    @Override
    public Mono<Long> markManyRead(String tenantId, String recipientId, List<String> notificationIds) {
        Set<String> wanted = Set.copyOf(notificationIds);
        return inbox(tenantId, recipientId, true).map(r -> r.notification().getId().value())
                .filter(wanted::contains).collectList()
                .flatMap(ids -> ids.isEmpty() ? Mono.just(0L) : reads.markRead(tenantId, recipientId, ids, Instant.now()));
    }
}
