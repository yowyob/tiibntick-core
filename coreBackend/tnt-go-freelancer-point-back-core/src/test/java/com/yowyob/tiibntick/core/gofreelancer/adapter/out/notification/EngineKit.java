package com.yowyob.tiibntick.core.gofreelancer.adapter.out.notification;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.AddressNotification;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification;
import com.yowyob.tiibntick.core.notify.application.port.out.INotifyControlPort;
import com.yowyob.tiibntick.core.notify.application.port.out.INotifyOutboxStore;
import com.yowyob.tiibntick.core.notify.application.service.ChannelPlan;
import com.yowyob.tiibntick.core.notify.application.service.UserNotifier;
import com.yowyob.tiibntick.core.notify.application.service.engine.NotificationEngine;
import com.yowyob.tiibntick.core.notify.application.service.engine.NotifySettings;
import com.yowyob.tiibntick.core.notify.domain.model.OutboxEntry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import reactor.core.publisher.Mono;

/**
 * The REAL {@link NotificationEngine} with an in-memory outbox and a stand-in for the Kernel-facing {@link UserNotifier}:
 * what a business flow asks for goes through the engine's rules, de-duplication, sobriety and outbox, and ends in
 * {@link #sent} with the channels the real plan would use. Nothing touches the Kernel.
 */
final class EngineKit {

    record Sent(UserNotification notification, List<String> channels) { }

    /** Records instead of calling the Kernel; answers with the channels of the real {@code ChannelPlan}. */
    static final class RecordingNotifier extends UserNotifier {
        final List<Sent> sent = new ArrayList<>();

        Sent only() {
            if (sent.size() != 1) throw new AssertionError("expected exactly one message, got " + sent.size());
            return sent.get(0);
        }

        RecordingNotifier() {
            super(null, null, Map.of());
        }

        @Override
        public Mono<List<String>> deliver(UserNotification n, Set<String> disabled, List<String> channelsOverride) {
            Map<String, List<String>> effective = new HashMap<>();
            if (channelsOverride != null && !channelsOverride.isEmpty()) {
                effective.put(n.kind().name(), channelsOverride);
            }
            List<String> plan = new ArrayList<>(ChannelPlan.of(n.kind(), n.contact(), effective));
            plan.removeAll(disabled == null ? Set.of() : disabled);
            sent.add(new Sent(n, plan));
            return Mono.just(plan);
        }

        @Override
        public Mono<List<String>> deliverAddress(AddressNotification n, Set<String> disabled, List<String> channelsOverride) {
            return Mono.just(List.of("EMAIL"));
        }
    }

    final RecordingNotifier notifier = new RecordingNotifier();
    final List<OutboxEntry> rows = new ArrayList<>();
    final NotificationEngine engine;

    EngineKit() {
        INotifyOutboxStore store = mock(INotifyOutboxStore.class);
        when(store.insert(any())).thenAnswer(i -> {
            rows.add(i.getArgument(0));
            return Mono.just(i.getArgument(0));
        });
        when(store.seenSince(any(), any())).thenReturn(Mono.just(false));
        when(store.countSentSince(any(), any())).thenReturn(Mono.just(0L));
        when(store.countSameSince(any(), any(), any())).thenReturn(Mono.just(0L));
        when(store.markSent(any(), any())).thenReturn(Mono.empty());
        INotifyControlPort control = mock(INotifyControlPort.class);
        // daytime whatever the clock says: no quiet hours, so that these tests do not depend on the hour
        when(control.settings()).thenReturn(Mono.just(
                new NotifySettings(true, Set.of(), false, 22, 6, "Africa/Douala", 20, 3, 300, 30, 3, 30, 30, 10)));
        when(control.ruleFor(any())).thenReturn(Mono.empty());
        engine = new NotificationEngine(notifier, store, control, new ObjectMapper().findAndRegisterModules(), null);
    }

    List<Sent> to(java.util.UUID user) {
        return notifier.sent.stream().filter(s -> user.equals(s.notification().userId())).toList();
    }
}
