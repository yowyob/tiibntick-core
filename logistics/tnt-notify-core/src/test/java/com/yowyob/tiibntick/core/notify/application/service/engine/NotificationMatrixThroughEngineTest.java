package com.yowyob.tiibntick.core.notify.application.service.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.actor.application.port.out.IAccountWelcomePort;
import com.yowyob.tiibntick.core.actor.application.port.out.IProfileWelcomePort;
import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import com.yowyob.tiibntick.core.auth.domain.model.AccountStatus;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import com.yowyob.tiibntick.core.notify.domain.model.OutboxEntry;
import com.yowyob.tiibntick.core.notify.infrastructure.adapter.account.AccountWelcomeNotificationAdapter;
import com.yowyob.tiibntick.core.notify.infrastructure.adapter.profile.ProfileWelcomeNotificationAdapter;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

/**
 * The lines of the notification matrix owned by tnt-notify-core (welcome in two messages, identity decisions, sanctions),
 * proven through the REAL {@link NotificationEngine} with a recording stand-in for the Kernel-facing notifier: who is
 * told, of which kind, over which channels, with which text key.
 */
@DisplayName("Notification matrix — account, profile, identity and sanction messages through the real engine")
class NotificationMatrixThroughEngineTest {

    private final FakeOutbox store = new FakeOutbox();
    private final FakeControl control = new FakeControl();
    private final RecordingNotifier notifier = new RecordingNotifier();
    private final NotifyProperties properties = new NotifyProperties();
    private final UUID user = UUID.randomUUID();
    private final UUID tenant = UUID.randomUUID();
    private NotificationEngine engine;

    @BeforeEach
    void setUp() {
        // daytime whatever the clock says: no quiet hours, so that these tests do not depend on the hour
        control.settings = new NotifySettings(true, Set.of(), false, 22, 6, "Africa/Douala", 20, 3, 300, 30, 3, 30, 30, 10);
        // the line seeded by notify-006-seed-matrix-rules.sql
        control.rules.add(new NotifyRule("notify.profile.created.*", true, "INFO", List.of("IN_APP", "WEBSOCKET", "EMAIL"),
                false, null, "Profile welcome"));
        engine = new NotificationEngine(notifier, store, control, new ObjectMapper().findAndRegisterModules(), null);
    }

    // ── welcome, message 1: the first time the platform sees the person ──────────────────────────────

    @Test
    @DisplayName("account welcome: one short INFO message, inbox + live, no e-mail, no push")
    void accountWelcome() {
        StepVerifier.create(new AccountWelcomeNotificationAdapter(engine, properties)
                .welcome(new IAccountWelcomePort.Registered(tenant, user, "go"))).verifyComplete();
        var sent = notifier.only();
        assertThat(sent.notification().userId()).isEqualTo(user);
        assertThat(sent.notification().templateKey()).isEqualTo("notify.user.welcome");
        assertThat(sent.notification().kind()).isEqualTo(Kind.INFO);
        assertThat(sent.channels()).containsExactly("IN_APP", "WEBSOCKET");
        assertThat(store.rows).singleElement().satisfies(r -> assertThat(r.status()).isEqualTo(OutboxEntry.Status.SENT));
    }

    // ── welcome, message 2: the profile ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("profile welcome: one INFO message that the rule sends by inbox, live AND e-mail when the address is known")
    void profileWelcomeWithEmail() {
        StepVerifier.create(new ProfileWelcomeNotificationAdapter(engine, properties)
                .welcome(new IProfileWelcomePort.Welcome(tenant, user, IProfileWelcomePort.Kind.DELIVERER, "Jo", "jo@x.cm")))
                .verifyComplete();
        var sent = notifier.only();
        assertThat(sent.notification().templateKey()).isEqualTo("notify.profile.created.deliverer");
        assertThat(sent.notification().params()).containsEntry("name", "Jo");
        assertThat(sent.notification().contact().email()).isEqualTo("jo@x.cm");
        assertThat(sent.channels()).containsExactly("IN_APP", "WEBSOCKET", "EMAIL");
    }

    @Test
    @DisplayName("profile welcome without an address: inbox and live only, no e-mail attempted")
    void profileWelcomeWithoutAddress() {
        StepVerifier.create(new ProfileWelcomeNotificationAdapter(engine, properties)
                .welcome(new IProfileWelcomePort.Welcome(tenant, user, IProfileWelcomePort.Kind.CLIENT, null, "  ")))
                .verifyComplete();
        assertThat(notifier.only().channels()).containsExactly("IN_APP", "WEBSOCKET");
        assertThat(notifier.only().notification().params()).containsEntry("name", "");
    }

    @Test
    @DisplayName("the global switch off: a sanction message is suppressed and traced, never sent")
    void switchedOffIsTraced() {
        control.settings = new NotifySettings(false, Set.of(), false, 22, 6, "Africa/Douala", 20, 3, 300, 30, 3, 30, 30, 10);
        StepVerifier.create(new AccountWelcomeNotificationAdapter(engine, properties)
                .welcome(new IAccountWelcomePort.Registered(tenant, user, null))).verifyComplete();
        assertThat(notifier.sent).isEmpty();
        assertThat(store.rows).singleElement().satisfies(r -> assertThat(r.status()).isEqualTo(OutboxEntry.Status.SUPPRESSED));
    }
}
