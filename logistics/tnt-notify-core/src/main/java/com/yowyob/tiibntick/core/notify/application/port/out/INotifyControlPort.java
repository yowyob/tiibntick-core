package com.yowyob.tiibntick.core.notify.application.port.out;

import com.yowyob.tiibntick.core.notify.application.service.engine.NotifyRule;
import com.yowyob.tiibntick.core.notify.application.service.engine.NotifySettings;
import java.util.List;
import java.util.UUID;
import reactor.core.publisher.Mono;

/** The settings and the rules catalogue of the sending system, edited by the administrator. */
public interface INotifyControlPort {

    /** Never fails: the defaults when the settings cannot be read. */
    Mono<NotifySettings> settings();

    Mono<NotifySettings> updateSettings(NotifySettings settings, UUID by);

    /** The rule that applies to this template key, if any. */
    Mono<NotifyRule> ruleFor(String templateKey);

    Mono<List<NotifyRule>> rules();

    Mono<NotifyRule> upsertRule(NotifyRule rule, UUID by);

    Mono<Boolean> deleteRule(String eventKey);
}
