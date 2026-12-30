package com.yowyob.tiibntick.core.notify.application.port.in;

import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification;
import java.time.Instant;
import java.util.UUID;
import reactor.core.publisher.Mono;

/**
 * Messages wanted at a given moment: a reminder, a deadline, the end of a suspension, a parcel waiting at a relay.
 * Durable (they survive a restart); one pending message per key, so that scheduling again replaces the former one.
 */
public interface IScheduleNotificationUseCase {

    /** Schedules {@code notification} for {@code at}; a pending message with the same key is replaced. Returns its id. */
    Mono<UUID> schedule(String key, UserNotification notification, Instant at);

    /** Cancels the pending message with this key; true when there was one. */
    Mono<Boolean> cancel(String key);
}
