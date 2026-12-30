package com.yowyob.tiibntick.core.notify.application.service.engine;

import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.AddressNotification;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification;
import com.yowyob.tiibntick.core.notify.application.service.ChannelPlan;
import com.yowyob.tiibntick.core.notify.application.service.UserNotifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import reactor.core.publisher.Mono;

/**
 * A stand-in for the real {@link UserNotifier} that touches no Kernel: it records what the engine hands it and answers
 * with the channels the real plan would use (kind defaults, rule override, channels switched off, missing addresses).
 */
public class RecordingNotifier extends UserNotifier {

    public record Sent(UserNotification notification, List<String> channels) { }

    public final List<Sent> sent = new ArrayList<>();
    public final List<AddressNotification> addresses = new ArrayList<>();

    public RecordingNotifier() {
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
        addresses.add(n);
        return Mono.just(List.of("EMAIL"));
    }

    public Sent only() {
        if (sent.size() != 1) {
            throw new AssertionError("expected one message, got " + sent.size() + ": " + sent);
        }
        return sent.get(0);
    }
}
