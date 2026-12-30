package com.yowyob.tiibntick.core.notify.application.service.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.notify.application.service.UserNotifier;
import com.yowyob.tiibntick.core.notify.domain.model.OutboxEntry;
import com.yowyob.tiibntick.core.notify.domain.model.OutboxEntry.Audience;
import com.yowyob.tiibntick.core.notify.domain.model.OutboxEntry.Status;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@DisplayName("Notification supervision: reasoned, validated and journaled")
class NotifySupervisionServiceTest {

    private final FakeOutbox store = new FakeOutbox();
    private final FakeControl control = new FakeControl();
    private final List<IAdminActionRecorder.AdminAction> journal = new ArrayList<>();
    private final UUID admin = UUID.randomUUID();
    private NotifySupervisionService service;

    @BeforeEach
    void setUp() {
        var json = new ObjectMapper();
        var notifier = mock(UserNotifier.class);
        var engine = new NotificationEngine(notifier, store, control, json, null);
        var worker = new OutboxProcessor(notifier, store, control, engine, json, null, null, null, null);
        service = new NotifySupervisionService(control, store, a -> {
            journal.add(a);
            return Mono.empty();
        }, worker);
    }

    private static NotifySettings with(int cap, int start, String zone, Set<String> off) {
        return new NotifySettings(true, off, true, start, 6, zone, cap, 3, 300, 30, 6, 30, 30, 10);
    }

    @Test
    @DisplayName("a change of settings needs a reason, is validated, stored and journaled with before and after")
    void updateSettings() {
        StepVerifier.create(service.updateSettings(with(10, 22, "UTC", Set.of("SMS")), " ", admin))
                .expectError(NotifySupervisionService.InvalidRequestException.class).verify();
        StepVerifier.create(service.updateSettings(with(10, 25, "UTC", Set.of()), "test", admin))
                .expectError(NotifySupervisionService.InvalidRequestException.class).verify();
        StepVerifier.create(service.updateSettings(with(10, 22, "Mars/Phobos", Set.of()), "test", admin))
                .expectError(NotifySupervisionService.InvalidRequestException.class).verify();
        StepVerifier.create(service.updateSettings(with(10, 22, "UTC", Set.of("TELEPATHY")), "test", admin))
                .expectError(NotifySupervisionService.InvalidRequestException.class).verify();
        assertThat(journal).isEmpty();
        assertThat(control.settings).isEqualTo(NotifySettings.defaults());

        StepVerifier.create(service.updateSettings(with(10, 22, "UTC", Set.of("SMS")), "trop de bruit la nuit", admin))
                .assertNext(s -> assertThat(s.hourlyCap()).isEqualTo(10)).verifyComplete();
        assertThat(control.settings.channelsOff()).containsExactly("SMS");
        assertThat(journal).singleElement().satisfies(a -> {
            assertThat(a.action()).isEqualTo("NOTIFY_SETTINGS_CHANGED");
            assertThat(a.reason()).isEqualTo("trop de bruit la nuit");
            assertThat(a.actorUserId()).isEqualTo(admin);
            assertThat(a.details()).containsKeys("before", "after");
        });
    }

    @Test
    @DisplayName("a rule is validated (wildcard only at the end, known kind and channels), stored and journaled; deleting an unknown one reports it")
    void rules() {
        StepVerifier.create(service.upsertRule(new NotifyRule("a*b", true, null, List.of(), false, null, ""), "x1x", admin))
                .expectError(NotifySupervisionService.InvalidRequestException.class).verify();
        StepVerifier.create(service.upsertRule(new NotifyRule("notify.x", true, "LOUD", List.of(), false, null, ""), "x1x", admin))
                .expectError(NotifySupervisionService.InvalidRequestException.class).verify();
        StepVerifier.create(service.upsertRule(new NotifyRule("notify.x", true, "INFO", List.of("FAX"), false, null, ""), "x1x", admin))
                .expectError(NotifySupervisionService.InvalidRequestException.class).verify();
        StepVerifier.create(service.upsertRule(new NotifyRule("notify.x", true, "INFO", List.of(), false, null, ""), "", admin))
                .expectError(NotifySupervisionService.InvalidRequestException.class).verify();
        assertThat(control.rules).isEmpty();

        service.upsertRule(new NotifyRule("notify.x.*", true, "IMPORTANT", List.of("PUSH"), true, 10, "d"), "essai", admin).block();
        assertThat(control.rules).hasSize(1);
        assertThat(journal).singleElement().satisfies(a -> assertThat(a.action()).isEqualTo("NOTIFY_RULE_CHANGED"));
        assertThat(service.deleteRule("notify.x.*", "fin d'essai", admin).block()).isTrue();
        assertThat(service.deleteRule("notify.x.*", "encore", admin).block()).isFalse();
        assertThat(journal).hasSize(2);
    }

    @Test
    @DisplayName("replay and cancel need a reason, act only on the right states, and are journaled")
    void replayAndCancel() {
        var dead = store.insert(OutboxEntry.of(Audience.USER, UUID.randomUUID(), "notify.a", "INFO", "{}", Status.DEAD, null,
                null, "k", null, null)).block();
        var held = store.insert(OutboxEntry.of(Audience.USER, UUID.randomUUID(), "notify.b", "INFO", "{}", Status.HELD, null,
                null, "k2", null, null)).block();
        StepVerifier.create(service.replay(dead.id(), "", admin)).expectError(NotifySupervisionService.InvalidRequestException.class).verify();
        assertThat(service.replay(held.id(), "pourquoi pas", admin).block()).isFalse();
        assertThat(service.replay(dead.id(), "panne résolue", admin).block()).isTrue();
        assertThat(service.cancel(held.id(), "doublon", admin).block()).isTrue();
        assertThat(service.cancel(held.id(), "encore", admin).block()).isFalse();
        assertThat(journal).extracting(IAdminActionRecorder.AdminAction::action).containsExactly("NOTIFY_REPLAY", "NOTIFY_CANCEL");
    }

    @Test
    @DisplayName("the outbox list refuses an unknown status and the statistics give the failure rate")
    void listAndStats() {
        StepVerifier.create(service.outbox("WAT", 10, 0)).expectError(NotifySupervisionService.InvalidRequestException.class).verify();
        store.insert(OutboxEntry.of(Audience.USER, UUID.randomUUID(), "notify.a", "INFO", "{}", Status.SENT, null, null, "1", null, null)).block();
        store.insert(OutboxEntry.of(Audience.USER, UUID.randomUUID(), "notify.a", "INFO", "{}", Status.DEAD, null, null, "2", null, null)).block();
        assertThat(service.outbox("sent", 10, 0).collectList().block()).hasSize(1);
        assertThat(service.stats(24).block()).satisfies(s -> {
            assertThat(s.failurePercent()).isEqualTo(50);
            assertThat(s.byStatus()).containsEntry("SENT", 1L).containsEntry("DEAD", 1L);
        });
    }
}
