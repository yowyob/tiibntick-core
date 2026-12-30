package com.yowyob.tiibntick.core.notify.application.service.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.AddressNotification;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Contact;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification;
import com.yowyob.tiibntick.core.notify.application.service.UserNotifier;
import com.yowyob.tiibntick.core.notify.domain.model.OutboxEntry;
import com.yowyob.tiibntick.core.notify.domain.model.OutboxEntry.Status;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@DisplayName("Notification engine: rules, de-duplication, sobriety, durable outbox, retries, secrets never stored")
class NotificationEngineTest {

    private final UserNotifier notifier = mock(UserNotifier.class);
    private final FakeOutbox store = new FakeOutbox();
    private final FakeControl control = new FakeControl();
    private final UUID user = UUID.randomUUID();
    private NotificationEngine engine;
    private OutboxProcessor worker;

    @BeforeEach
    void setUp() {
        // daytime whatever the clock says: no quiet hours, so that these tests do not depend on the hour
        control.settings = new NotifySettings(true, Set.of(), false, 22, 6, "Africa/Douala", 20, 3, 300, 30, 3, 30, 30, 10);
        ObjectMapper json = new ObjectMapper().findAndRegisterModules();
        engine = new NotificationEngine(notifier, store, control, json, null);
        worker = new OutboxProcessor(notifier, store, control, engine, json, null, null, null, null);
        when(notifier.deliver(any(), any(), any())).thenReturn(Mono.just(List.of("IN_APP", "WEBSOCKET")));
        when(notifier.deliverAddress(any(), any(), any())).thenReturn(Mono.just(List.of("EMAIL")));
    }

    private UserNotification n(String key, Kind kind) {
        return new UserNotification("t", null, user, "app", key, Map.of("ref", "A1"), kind, Contact.NONE, Map.of());
    }

    private List<OutboxEntry> rows(Status s) {
        return store.rows.stream().filter(r -> r.status() == s).toList();
    }

    @Test
    @DisplayName("an ordinary message is delivered and recorded as sent with its channels")
    void sent() {
        StepVerifier.create(engine.notifyUser(n("notify.x", Kind.INFO))).expectNext(List.of("IN_APP", "WEBSOCKET")).verifyComplete();
        assertThat(store.rows).singleElement().satisfies(r -> {
            assertThat(r.status()).isEqualTo(Status.SENT);
            assertThat(r.sentChannels()).contains("IN_APP");
            assertThat(r.payload()).contains("notify.x");
        });
    }

    @Test
    @DisplayName("the same message twice within the window is delivered once")
    void deduplicated() {
        engine.notifyUser(n("notify.x", Kind.INFO)).block();
        StepVerifier.create(engine.notifyUser(n("notify.x", Kind.INFO))).expectNext(List.of()).verifyComplete();
        assertThat(store.rows).hasSize(1);
        verify(notifier, org.mockito.Mockito.times(1)).deliver(any(), any(), any());
    }

    @Test
    @DisplayName("the global switch and a rule can turn messages off; the refusal is traced, nothing is sent")
    void switchedOff() {
        control.rules.add(new NotifyRule("notify.quiet.*", false, null, List.of(), false, null, "off"));
        StepVerifier.create(engine.notifyUser(n("notify.quiet.thing", Kind.INFO))).expectNext(List.of()).verifyComplete();
        control.settings = new NotifySettings(false, Set.of(), false, 22, 6, "Africa/Douala", 20, 3, 300, 30, 3, 30, 30, 10);
        StepVerifier.create(engine.notifyUser(n("notify.other", Kind.INFO))).expectNext(List.of()).verifyComplete();
        verify(notifier, never()).deliver(any(), any(), any());
        assertThat(rows(Status.SUPPRESSED)).hasSize(2);
    }

    @Test
    @DisplayName("a rule can change the kind and the channels, and the most specific rule wins")
    void ruleOverrides() {
        control.rules.add(new NotifyRule("notify.*", true, "INFO", List.of(), false, null, "generic"));
        control.rules.add(new NotifyRule("notify.pay.*", true, "IMPORTANT", List.of("PUSH"), false, null, "payments"));
        engine.notifyUser(n("notify.pay.done", Kind.INFO)).block();
        var captured = org.mockito.ArgumentCaptor.forClass(UserNotification.class);
        verify(notifier).deliver(captured.capture(), any(), org.mockito.ArgumentMatchers.eq(List.of("PUSH")));
        assertThat(captured.getValue().kind()).isEqualTo(Kind.IMPORTANT);
    }

    @Test
    @DisplayName("during the quiet hours an info message is held, a critical one goes out")
    void quietHours() {
        control.settings = new NotifySettings(true, Set.of(), true, 0, 23, "UTC", 20, 3, 300, 30, 3, 30, 30, 10);
        // 0h-23h quiet in UTC: always quiet except 23h; use a window covering the whole day through start==end trick is off,
        // so assert on both outcomes depending on the hour is avoided by covering 24 h with two overlapping settings:
        control.settings = new NotifySettings(true, Set.of(), true, 1, 0, "UTC", 20, 3, 300, 30, 3, 30, 30, 10);
        engine.notifyUser(n("notify.a", Kind.INFO)).block();
        engine.notifyUser(n("notify.b", Kind.CRITICAL)).block();
        int hour = java.time.ZonedDateTime.now(java.time.ZoneOffset.UTC).getHour();
        if (hour == 0) {
            assertThat(rows(Status.SENT)).hasSize(2);
        } else {
            assertThat(rows(Status.HELD)).singleElement().satisfies(r -> assertThat(r.holdReason()).isEqualTo("QUIET_HOURS"));
            assertThat(rows(Status.SENT)).singleElement().satisfies(r -> assertThat(r.templateKey()).isEqualTo("notify.b"));
        }
    }

    @Test
    @DisplayName("a burst is grouped, then sent as one digest by the worker")
    void burstDigest() {
        for (int i = 0; i < 6; i++) {
            engine.notifyUser(new UserNotification("t", null, user, "app", "notify.chat", Map.of("n", i), Kind.INFO,
                    Contact.NONE, Map.of())).block();
        }
        assertThat(rows(Status.SENT)).hasSize(3);
        assertThat(rows(Status.GROUPED)).hasSize(3);
        store.rows.replaceAll(r -> r.status() == Status.GROUPED
                ? new OutboxEntry(r.id(), r.audience(), r.userId(), r.templateKey(), r.notifyKind(), r.payload(), r.status(),
                r.attempts(), Instant.now().minusSeconds(1), r.createdAt(), r.updatedAt(), r.sentAt(), r.sentChannels(),
                r.lastError(), r.holdReason(), r.dedupeKey(), r.groupKey(), r.scheduleKey(), r.tracked()) : r);
        var pass = worker.runOnce().block();
        assertThat(pass.digests()).isEqualTo(1);
        assertThat(rows(Status.MERGED)).hasSize(3);
        assertThat(store.rows).anySatisfy(r -> {
            assertThat(r.templateKey()).isEqualTo(OutboxProcessor.DIGEST_TEMPLATE);
            assertThat(r.status()).isEqualTo(Status.SENT);
        });
    }

    @Test
    @DisplayName("a failed sending is kept and retried with a growing delay, then given up after the maximum attempts")
    void retryThenDead() {
        when(notifier.deliver(any(), any(), any())).thenReturn(Mono.just(List.of()));
        StepVerifier.create(engine.notifyUser(n("notify.x", Kind.IMPORTANT))).expectNext(List.of()).verifyComplete();
        assertThat(rows(Status.RETRY)).singleElement().satisfies(r -> assertThat(r.attempts()).isEqualTo(1));
        for (int i = 0; i < 2; i++) {
            store.makeDue();
            worker.runOnce().block();
        }
        assertThat(rows(Status.DEAD)).singleElement().satisfies(r -> assertThat(r.attempts()).isEqualTo(3));
    }

    @Test
    @DisplayName("a message that fails once then succeeds ends as sent")
    void retrySucceeds() {
        when(notifier.deliver(any(), any(), any())).thenReturn(Mono.just(List.of()), Mono.just(List.of("EMAIL")));
        engine.notifyUser(n("notify.x", Kind.IMPORTANT)).block();
        store.makeDue();
        var pass = worker.runOnce().block();
        assertThat(pass.delivered()).isEqualTo(1);
        assertThat(rows(Status.SENT)).hasSize(1);
    }

    @Test
    @DisplayName("a secret is never written to the outbox, and a failed one is given up, not retried from storage")
    void secretNeverStored() {
        when(notifier.deliver(any(), any(), any())).thenReturn(Mono.just(List.of()));
        var secret = new UserNotification("t", null, user, "app", "notify.code", Map.of("code", "123456"), Kind.SECRET,
                Contact.NONE, Map.of());
        StepVerifier.create(engine.notifyUser(secret)).expectNext(List.of()).verifyComplete();
        assertThat(store.rows).singleElement().satisfies(r -> {
            assertThat(r.payload()).isNull();
            assertThat(r.status()).isEqualTo(Status.DEAD);
            assertThat(r.dedupeKey()).doesNotContain("123456");
        });
        assertThat(store.rows.toString()).doesNotContain("123456");
    }

    @Test
    @DisplayName("scheduling replaces the pending message of the same key and cancelling removes it; a secret cannot be scheduled")
    void scheduling() {
        Instant at = Instant.now().plusSeconds(3600);
        engine.schedule("remind:1", n("notify.remind", Kind.INFO), at).block();
        engine.schedule("remind:1", n("notify.remind", Kind.INFO), at.plusSeconds(60)).block();
        assertThat(rows(Status.SCHEDULED)).hasSize(1);
        assertThat(engine.cancel("remind:1").block()).isTrue();
        assertThat(rows(Status.SCHEDULED)).isEmpty();
        StepVerifier.create(engine.schedule("s", n("notify.code", Kind.SECRET), at)).expectError(IllegalArgumentException.class).verify();
    }

    @Test
    @DisplayName("a scheduled message is sent by the worker once it is due, not before")
    void scheduledDue() {
        engine.schedule("remind:2", n("notify.remind", Kind.INFO), Instant.now().plusSeconds(3600)).block();
        assertThat(worker.runOnce().block().delivered()).isZero();
        store.makeDue();
        assertThat(worker.runOnce().block().delivered()).isEqualTo(1);
        assertThat(rows(Status.SENT)).hasSize(1);
    }

    @Test
    @DisplayName("an address with no account is served, de-duplicated, and a secret to it stores no content")
    void address() {
        var a = new AddressNotification("t", null, "notify.recipient", Map.of("ref", "A1"), Kind.CRITICAL,
                new Contact("a@b.c", null));
        StepVerifier.create(engine.notifyAddress(a)).expectNext(List.of("EMAIL")).verifyComplete();
        StepVerifier.create(engine.notifyAddress(a)).expectNext(List.of()).verifyComplete();
        assertThat(store.rows).hasSize(1);
        var secret = new AddressNotification("t", null, "notify.recipient_code", Map.of("code", "654321"), Kind.SECRET,
                new Contact("a@b.c", null));
        engine.notifyAddress(secret).block();
        assertThat(store.rows.toString()).doesNotContain("654321");
    }

    @Test
    @DisplayName("if the engine itself breaks, the message still goes through the plain notifier")
    void neverBlocksTheBusinessFlow() {
        var broken = new NotificationEngine(notifier, store, new FakeControl() {
            @Override
            public Mono<NotifySettings> settings() {
                return Mono.error(new IllegalStateException("db down"));
            }
        }, new ObjectMapper(), null);
        when(notifier.notifyUser(any())).thenReturn(Mono.just(List.of("IN_APP")));
        StepVerifier.create(broken.notifyUser(n("notify.x", Kind.INFO))).expectNext(List.of("IN_APP")).verifyComplete();
    }
}
