package com.yowyob.tiibntick.core.realtime.adapter.in.websocket;

import java.nio.charset.StandardCharsets;
import java.time.Clock;

/**
 * Per-session limits on what a client may send (audit SEC-025): a frame larger than {@code maxPayloadBytes} or more
 * than {@code maxFramesPerSecond} frames in one second reject the session instead of being processed. One instance
 * per session; the handler calls it from the session's inbound pipeline only, so it needs no locking.
 */
final class InboundFrameGuard {

    /** Why a session is closed. */
    static final class Rejected extends RuntimeException {
        Rejected(String reason) {
            super(reason, null, false, false);
        }
    }

    static final int DEFAULT_MAX_PAYLOAD_BYTES = 64 * 1024;
    static final int DEFAULT_MAX_FRAMES_PER_SECOND = 50;

    private final int maxPayloadBytes;
    private final int maxFramesPerSecond;
    private final Clock clock;
    private long windowSecond = Long.MIN_VALUE;
    private int framesInWindow;

    InboundFrameGuard() {
        this(DEFAULT_MAX_PAYLOAD_BYTES, DEFAULT_MAX_FRAMES_PER_SECOND, Clock.systemUTC());
    }

    InboundFrameGuard(int maxPayloadBytes, int maxFramesPerSecond, Clock clock) {
        this.maxPayloadBytes = maxPayloadBytes;
        this.maxFramesPerSecond = maxFramesPerSecond;
        this.clock = clock;
    }

    /** @throws Rejected when the frame is too large or the session sends too fast */
    void check(String payload) {
        if (payload != null && payload.length() > maxPayloadBytes
                && payload.getBytes(StandardCharsets.UTF_8).length > maxPayloadBytes) {
            throw new Rejected("Frame too large");
        }
        long second = clock.millis() / 1000;
        if (second != windowSecond) {
            windowSecond = second;
            framesInWindow = 0;
        }
        if (++framesInWindow > maxFramesPerSecond) {
            throw new Rejected("Too many frames");
        }
    }
}
