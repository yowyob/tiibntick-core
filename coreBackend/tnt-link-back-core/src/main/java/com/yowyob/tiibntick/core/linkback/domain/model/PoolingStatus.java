package com.yowyob.tiibntick.core.linkback.domain.model;

public enum PoolingStatus {
    /** Waiting for both answers. */
    SUGGESTED,
    /** Both accepted; the first courier takes the parcel to the relay point. */
    ACCEPTED,
    /** Waiting at the relay point; the first courier is responsible until the second one confirms reception. */
    DEPOSITED,
    /** The second courier received the parcel: the transfer is done. */
    COMPLETED,
    DECLINED,
    EXPIRED,
    CANCELLED;

    public boolean isLive() {
        return this == SUGGESTED || this == ACCEPTED || this == DEPOSITED;
    }
}
