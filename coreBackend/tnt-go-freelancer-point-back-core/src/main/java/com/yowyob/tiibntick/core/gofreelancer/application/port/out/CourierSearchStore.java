package com.yowyob.tiibntick.core.gofreelancer.application.port.out;

import reactor.core.publisher.Flux;

import java.util.UUID;

/** Finds approved couriers by name or phone, for a relay counter that hands a parcel over (D-344). */
public interface CourierSearchStore {

    /** A courier as a counter may see them: no phone, no e-mail, last name reduced to its initial. */
    record Found(UUID userId, String displayName, String photoUrl, String availability) { }

    /** Approved, active couriers whose first or last name contains {@code name} (case and accents ignored). */
    Flux<Found> byName(String name, int limit);

    /** The approved, active courier whose phone has exactly these digits. */
    Flux<Found> byPhoneDigits(String digits, int limit);
}
