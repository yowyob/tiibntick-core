package com.yowyob.tiibntick.core.notify.application.service.engine;

import com.yowyob.tiibntick.core.notify.application.port.out.INotifyControlPort;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import reactor.core.publisher.Mono;

/** In-memory settings and rules for the engine tests. */
class FakeControl implements INotifyControlPort {

    NotifySettings settings = NotifySettings.defaults();
    final List<NotifyRule> rules = new ArrayList<>();

    @Override
    public Mono<NotifySettings> settings() {
        return Mono.just(settings);
    }

    @Override
    public Mono<NotifySettings> updateSettings(NotifySettings s, UUID by) {
        settings = s;
        return Mono.just(s);
    }

    @Override
    public Mono<NotifyRule> ruleFor(String templateKey) {
        return Mono.justOrEmpty(rules.stream().filter(r -> r.matches(templateKey))
                .max(Comparator.comparingInt(NotifyRule::specificity)));
    }

    @Override
    public Mono<List<NotifyRule>> rules() {
        return Mono.just(List.copyOf(rules));
    }

    @Override
    public Mono<NotifyRule> upsertRule(NotifyRule rule, UUID by) {
        rules.removeIf(r -> r.eventKey().equals(rule.eventKey()));
        rules.add(rule);
        return Mono.just(rule);
    }

    @Override
    public Mono<Boolean> deleteRule(String eventKey) {
        return Mono.just(rules.removeIf(r -> r.eventKey().equals(eventKey)));
    }
}
