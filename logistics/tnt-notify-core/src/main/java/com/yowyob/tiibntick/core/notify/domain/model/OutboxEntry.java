package com.yowyob.tiibntick.core.notify.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * One notification request of the automatic sending system, kept until it is delivered, given up on or cancelled.
 *
 * <p>{@code payload} is the JSON of the request; it is {@code null} for a secret (a handover code is never stored), so
 * that such a row can be tracked but never replayed. {@code availableAt} is when the row may next be tried: now for a
 * retry, the end of the quiet hours for a held message, the wanted instant for a scheduled one.
 */
public record OutboxEntry(UUID id, Audience audience, UUID userId, String templateKey, String notifyKind, String payload,
                          Status status, int attempts, Instant availableAt, Instant createdAt, Instant updatedAt,
                          Instant sentAt, String sentChannels, String lastError, String holdReason, String dedupeKey,
                          String groupKey, String scheduleKey, boolean tracked) {

    public enum Audience { USER, ADDRESS }

    public enum Status {
        /** Waiting for its first try. */ PENDING,
        /** Being sent right now (a crashed worker's rows are picked up again after a while). */ SENDING,
        /** A try failed; the next one is at {@code availableAt}. */ RETRY,
        /** Kept back (quiet hours, hourly cap) until {@code availableAt}. */ HELD,
        /** One of a burst of the same message; sent as one digest at {@code availableAt}. */ GROUPED,
        /** Wanted at a given instant (reminder, deadline). */ SCHEDULED,
        SENT, DEAD, CANCELLED,
        /** Switched off by a rule or the global switch. */ SUPPRESSED,
        /** Folded into a digest. */ MERGED
    }

    public static final int MAX_ERROR = 500;

    public boolean isSecret() {
        return "SECRET".equals(notifyKind);
    }

    public OutboxEntry withStatus(Status s) {
        return new OutboxEntry(id, audience, userId, templateKey, notifyKind, payload, s, attempts, availableAt, createdAt,
                Instant.now(), sentAt, sentChannels, lastError, holdReason, dedupeKey, groupKey, scheduleKey, tracked);
    }

    /** A fresh row of this request, ready to be inserted. */
    public static OutboxEntry of(Audience audience, UUID userId, String templateKey, String notifyKind, String payload,
                                 Status status, Instant availableAt, String holdReason, String dedupeKey,
                                 String groupKey, String scheduleKey) {
        Instant now = Instant.now();
        return new OutboxEntry(UUID.randomUUID(), audience, userId, templateKey, notifyKind, payload, status, 0,
                availableAt == null ? now : availableAt, now, now, null, null, null, holdReason, dedupeKey, groupKey,
                scheduleKey, false);
    }
}
