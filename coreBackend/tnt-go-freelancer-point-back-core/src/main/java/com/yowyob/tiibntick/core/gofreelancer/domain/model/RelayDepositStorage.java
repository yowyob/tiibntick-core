package com.yowyob.tiibntick.core.gofreelancer.domain.model;

import java.time.Instant;
import java.util.List;

/**
 * What the relay counter sees of a deposit beyond the deposit itself: the real end of the custody period and the
 * reminders scheduled for it, both read from {@code tnt-delivery-core} (the delivery owns the storage deadline).
 *
 * <p>Carries no contact of the sender, the recipient or the courier: only dates, a status and the deposit as
 * {@code GET /api/relay-deposits/...} already shows it.
 *
 * @param deposit        the deposit, unchanged
 * @param deliveryStatus status of the delivery in the core, {@code null} when no delivery is found
 * @param storageDays    storage days granted ({@code null} when the deposit has no storage deadline)
 * @param storageEndsAt  end of the custody period ({@code null} when none: intermediate stop, parcel already
 *                       retrieved, delivery unknown)
 * @param storageState   {@link #RUNNING}, {@link #EXPIRED} (deadline passed, the core has not failed the delivery
 *                       yet) or {@link #NONE}
 * @param reminders      the reminders of the custody period, in chronological order (empty when none)
 * @param trackingCode   D-419: the public tracking code of the parcel (the one the map of Link resolves), {@code null}
 *                       when the delivery is unknown. {@code deposit.packetId} is the parcel id, not this code.
 */
public record RelayDepositStorage(RelayDeposit deposit,
                                  String deliveryStatus,
                                  Integer storageDays,
                                  Instant storageEndsAt,
                                  String storageState,
                                  List<Reminder> reminders,
                                  String trackingCode) {

    public RelayDepositStorage(RelayDeposit deposit, String deliveryStatus, Integer storageDays, Instant storageEndsAt,
                               String storageState, List<Reminder> reminders) {
        this(deposit, deliveryStatus, storageDays, storageEndsAt, storageState, reminders, null);
    }

    public static final String RUNNING = "RUNNING";
    public static final String EXPIRED = "EXPIRED";
    public static final String NONE = "NONE";

    /** The first and the second early reminder (D-315, D-341), then the one raised before the end of storage. */
    public static final String EARLY_1 = "EARLY_1";
    public static final String EARLY_2 = "EARLY_2";
    public static final String STORAGE_EXPIRING = "STORAGE_EXPIRING";

    /**
     * A reminder of the custody period.
     *
     * @param kind        {@link #EARLY_1}, {@link #EARLY_2} or {@link #STORAGE_EXPIRING}
     * @param scheduledAt when it is due
     * @param sent        whether the core already raised it
     * @param sentAt      when it was raised: only known for {@link #STORAGE_EXPIRING} (the core keeps no sending time
     *                    for the early ones), {@code null} otherwise
     */
    public record Reminder(String kind, Instant scheduledAt, boolean sent, Instant sentAt) {
    }

    public RelayDepositStorage {
        reminders = reminders == null ? List.of() : List.copyOf(reminders);
    }

    /** A deposit whose custody period is unknown or finished. */
    public static RelayDepositStorage withoutStorage(RelayDeposit deposit, String deliveryStatus) {
        return new RelayDepositStorage(deposit, deliveryStatus, null, null, NONE, List.of(), null);
    }

    /** The same, knowing the public tracking code of the parcel. */
    public static RelayDepositStorage withoutStorage(RelayDeposit deposit, String deliveryStatus, String trackingCode) {
        return new RelayDepositStorage(deposit, deliveryStatus, null, null, NONE, List.of(), trackingCode);
    }
}
