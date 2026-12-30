package com.yowyob.tiibntick.core.delivery.domain.model.valueobject;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Deposit of a parcel at a relay hub (row D7): the inventory entry created beforehand by the relay flow
 * ({@code RelayDepositService}), the deposit time and the storage deadline computed from the thresholds
 * (QO-30: effective storage = min(client request, relay storage)).
 *
 * @param hubId                 relay hub
 * @param hubPackageEntryId     inventory entry of the deposit, may be {@code null} for a flow without inventory
 * @param depositedAt           deposit time (start of storage)
 * @param destination           whether the hub is the destination of the delivery (storage and D12 apply)
 * @param requestedStorageDays  storage asked by the client, may be {@code null}
 * @param relayStorageDays      effective storage days granted
 * @param storageExpiresAt      end of storage ({@code null} when not a destination)
 * @param reminderAt            when the reminder is due ({@code null} when not a destination)
 */
public record RelayDeposit(UUID hubId, UUID hubPackageEntryId, Instant depositedAt, boolean destination,
                           Integer requestedStorageDays, Integer relayStorageDays, Instant storageExpiresAt,
                           Instant reminderAt, Instant firstEarlyReminderAt, Instant secondEarlyReminderAt) {

    /** A deposit without early reminders. */
    public RelayDeposit(UUID hubId, UUID hubPackageEntryId, Instant depositedAt, boolean destination,
                        Integer requestedStorageDays, Integer relayStorageDays, Instant storageExpiresAt,
                        Instant reminderAt) {
        this(hubId, hubPackageEntryId, depositedAt, destination, requestedStorageDays, relayStorageDays,
                storageExpiresAt, reminderAt, null, null);
    }

    /**
     * The same deposit with its two early reminders, in days after the deposit (D-341, 0 = none). A reminder that
     * would fall on or after the reminder before the end of storage, or after the end of storage, is dropped: reminders
     * never overlap and never come once the parcel is due to go back.
     */
    public RelayDeposit withEarlyReminders(int firstDay, int secondDay) {
        Instant first = early(firstDay);
        Instant second = early(secondDay);
        if (first == null) { // the reminders are used in order: a missing first one leaves the second as the only one
            first = second;
            second = null;
        }
        return new RelayDeposit(hubId, hubPackageEntryId, depositedAt, destination, requestedStorageDays,
                relayStorageDays, storageExpiresAt, reminderAt, first, second);
    }

    private Instant early(int day) {
        if (!destination || day <= 0) {
            return null;
        }
        Instant at = depositedAt.plus(java.time.Duration.ofDays(day));
        boolean beforeLast = reminderAt == null || at.isBefore(reminderAt);
        boolean beforeEnd = storageExpiresAt == null || at.isBefore(storageExpiresAt);
        return beforeLast && beforeEnd ? at : null;
    }

    public RelayDeposit {
        Objects.requireNonNull(hubId, "hubId");
        depositedAt = depositedAt == null ? Instant.now() : depositedAt;
    }

    /** An intermediate stop, or a deposit whose storage is not computed (no deadline). */
    public static RelayDeposit at(UUID hubId) {
        return new RelayDeposit(hubId, null, Instant.now(), false, null, null, null, null);
    }
}
