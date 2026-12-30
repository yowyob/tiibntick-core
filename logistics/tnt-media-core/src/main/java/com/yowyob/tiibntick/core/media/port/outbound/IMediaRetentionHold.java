package com.yowyob.tiibntick.core.media.port.outbound;

import java.util.UUID;
import reactor.core.publisher.Mono;

/**
 * Outbound port — a file that another module holds (the proof of a delivery frozen by an open dispute, D-371, LOG-M-003)
 * must not be purged when its retention ends. Implemented by the module that holds the file; absent, nothing is held.
 */
public interface IMediaRetentionHold {

    /** Whether the stored file must be kept for now. */
    Mono<Boolean> isHeld(UUID fileId);
}
