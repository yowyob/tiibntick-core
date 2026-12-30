package com.yowyob.tiibntick.core.gofreelancer.adapter.out.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpClientRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.service.AdminBroadcastService;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

/**
 * The administrator's broadcast (D-334) travels through the REAL chain — {@code AdminBroadcastService} →
 * {@code GofpNotifyPushAdapter} → the REAL {@code NotificationEngine} — so it is capped, de-duplicated, traced in the
 * outbox and sent over the channels of its kind like every other message.
 */
@DisplayName("Administrator broadcast through the real notification engine")
class AdminBroadcastThroughEngineTest {

    private final EngineKit kit = new EngineKit();
    private final GofpUserRepository users = mock(GofpUserRepository.class);
    private final UUID admin = UUID.randomUUID();
    private AdminBroadcastService service;

    @BeforeEach
    void wire() {
        GofpNotifyPushAdapter adapter = new GofpNotifyPushAdapter(null, new NotifyProperties());
        adapter.setNotifier(kit.engine);
        adapter.setUsers(users);
        service = new AdminBroadcastService(mock(GofpFreelancerRepository.class), mock(GofpClientRepository.class),
                users, adapter);
        IAdminActionRecorder journal = mock(IAdminActionRecorder.class);
        when(journal.record(any())).thenReturn(Mono.empty());
        service.setJournal(journal);
    }

    @Test
    @DisplayName("an INFO broadcast to chosen people: one engine message each, with the stored template and its params")
    void info() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();

        var result = service.broadcast("USERS", List.of(a, b), "INFO", "Maintenance", "Tonight 22:00", admin).block();

        assertThat(result).containsEntry("recipients", 2).containsEntry("sent", 2).containsEntry("failed", 0);
        assertThat(kit.notifier.sent).hasSize(2);
        assertThat(kit.to(a)).singleElement().satisfies(s -> {
            assertThat(s.notification().templateKey()).isEqualTo("notify.admin.broadcast");
            assertThat(s.notification().kind()).isEqualTo(Kind.INFO);
            assertThat(s.notification().params()).containsEntry("title", "Maintenance").containsEntry("message", "Tonight 22:00");
            assertThat(s.channels()).containsExactly("IN_APP", "WEBSOCKET");
        });
        assertThat(kit.rows).hasSize(2);
    }

    @Test
    @DisplayName("a CRITICAL broadcast reads the address of the person and also goes by WhatsApp / SMS / e-mail")
    void critical() {
        UUID a = UUID.randomUUID();
        when(users.findByCoreUserId(a)).thenReturn(Mono.just(
                GofpUser.builder().coreUserId(a).email("a@b.cm").phone("+237600000000").build()));

        service.broadcast("USERS", List.of(a), "CRITICAL", "Alert", "Read this", admin).block();

        var sent = kit.notifier.only();
        assertThat(sent.notification().kind()).isEqualTo(Kind.CRITICAL);
        assertThat(sent.notification().contact().email()).isEqualTo("a@b.cm");
        assertThat(sent.channels()).contains("IN_APP", "PUSH", "EMAIL", "WHATSAPP");
    }

    @Test
    @DisplayName("the same person written twice in the same call is written once (people are de-duplicated before the engine)")
    void duplicatedRecipient() {
        UUID a = UUID.randomUUID();
        service.broadcast("USERS", List.of(a, a), "IMPORTANT", "t", "m", admin).block();
        assertThat(kit.to(a)).hasSize(1);
        assertThat(kit.to(a).get(0).notification().kind()).isEqualTo(Kind.IMPORTANT);
    }
}
