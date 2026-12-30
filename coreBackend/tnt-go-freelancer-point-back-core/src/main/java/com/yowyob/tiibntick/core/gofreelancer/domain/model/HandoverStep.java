package com.yowyob.tiibntick.core.gofreelancer.domain.model;

/** The steps of a delivery that are certified by a code typed by the person who receives the parcel (D-269). */
public enum HandoverStep {
    /** The courier takes the parcel from the sender: the sender's pickup code. */
    PICKUP,
    /** The courier hands the parcel to the final recipient: the recipient's delivery code. */
    DELIVERY,
    /** The courier deposits the parcel at a relay point: the deposit code held by the counter. */
    RELAY_DEPOSIT,
    /** The next courier takes the parcel out of an intermediate relay point: the exit code held by the counter. */
    RELAY_EXIT,
    /** The recipient collects the parcel at the destination relay point: the delivery code. */
    RELAY_RETRIEVAL
}
