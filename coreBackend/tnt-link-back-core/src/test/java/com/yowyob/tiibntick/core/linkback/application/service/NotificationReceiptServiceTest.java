package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.linkback.application.port.in.QueryLinkNotificationsUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.NotificationReadRepository;
import com.yowyob.tiibntick.core.notify.domain.enums.NotificationChannel;
import com.yowyob.tiibntick.core.notify.domain.enums.NotificationPriority;
import com.yowyob.tiibntick.core.notify.domain.model.Notification;
import com.yowyob.tiibntick.core.notify.domain.vo.NotificationId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Notification read receipts")
class NotificationReceiptServiceTest {

    private static final String TENANT = "t1";
    private static final String ME = "me";

    /** An in-memory receipt book, keyed like the table: (recipient, notification). */
    private static final class Book implements NotificationReadRepository {
        final Map<String, Instant> read = new HashMap<>();

        @Override
        public Mono<Long> markRead(String tenantId, String recipientId, Collection<String> ids, Instant now) {
            return Mono.just(ids.stream().filter(id -> read.putIfAbsent(recipientId + "|" + id, now) == null).count());
        }

        @Override
        public Mono<Map<String, Instant>> readAt(String recipientId, Collection<String> ids) {
            Map<String, Instant> out = new HashMap<>();
            ids.forEach(id -> {
                Instant at = read.get(recipientId + "|" + id);
                if (at != null) out.put(id, at);
            });
            return Mono.just(out);
        }
    }

    private Book book;
    private NotificationReceiptService service;
    private Notification first;
    private Notification second;

    private static Notification notification(String id, String body) {
        return new Notification(new NotificationId(id), TENANT, null, ME, NotificationChannel.IN_APP_WEBSOCKET, body, NotificationPriority.NORMAL);
    }

    @BeforeEach
    void setUp() {
        book = new Book();
        first = notification("n1", "one");
        second = notification("n2", "two");
        QueryLinkNotificationsUseCase notifications = mock(QueryLinkNotificationsUseCase.class);
        when(notifications.forRecipient(TENANT, ME)).thenReturn(Flux.just(first, second));
        service = new NotificationReceiptService(notifications, book);
    }

    @Test
    @DisplayName("everything is unread at first; opening one leaves the other unread")
    void markOne() {
        assertThat(service.unreadCount(TENANT, ME).block()).isEqualTo(2);
        var receipt = service.markRead(TENANT, ME, "n1").block();
        assertThat(receipt.read()).isTrue();
        assertThat(service.unreadCount(TENANT, ME).block()).isEqualTo(1);
        assertThat(service.inbox(TENANT, ME, true).map(r -> r.notification().getId().value()).collectList().block()).containsExactly("n2");
        assertThat(service.inbox(TENANT, ME, false).collectList().block()).hasSize(2);
    }

    @Test
    @DisplayName("reading twice keeps the first reading time")
    void firstReadingTimeIsKept() throws Exception {
        Instant firstAt = service.markRead(TENANT, ME, "n1").block().readAt();
        Thread.sleep(5);
        assertThat(service.markRead(TENANT, ME, "n1").block().readAt()).isEqualTo(firstAt);
    }

    @Test
    @DisplayName("a notification that is not the person's is a 404, and nothing is written")
    void notMine() {
        StepVerifier.create(service.markRead(TENANT, ME, "n999")).expectError(ResponseStatusException.class).verify();
        assertThat(book.read).isEmpty();
    }

    @Test
    @DisplayName("mark-all reads every unread notification once; marking many ignores ids that are not the person's")
    void markAllAndMany() {
        assertThat(service.markManyRead(TENANT, ME, java.util.List.of("n2", "nope")).block()).isEqualTo(1);
        assertThat(service.markAllRead(TENANT, ME).block()).isEqualTo(1);
        assertThat(service.markAllRead(TENANT, ME).block()).isEqualTo(0);
        assertThat(service.unreadCount(TENANT, ME).block()).isZero();
    }
}
