package com.yowyob.tiibntick.core.realtime.adapter.in.websocket;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InboundFrameGuardTest {

    /** A clock the test moves by hand. */
    private static final class Manual extends Clock {
        Instant now = Instant.parse("2026-12-25T10:00:00Z");
        public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(java.time.ZoneId zone) { return this; }
        public Instant instant() { return now; }
    }

    @Test
    void anOversizedFrameIsRejected() {
        InboundFrameGuard guard = new InboundFrameGuard(10, 100, new Manual());
        assertThatCode(() -> guard.check("0123456789")).doesNotThrowAnyException();
        assertThatThrownBy(() -> guard.check("01234567890")).isInstanceOf(InboundFrameGuard.Rejected.class)
                .hasMessage("Frame too large");
    }

    @Test
    void tooManyFramesInOneSecondAreRejectedAndTheNextSecondStartsFresh() {
        Manual clock = new Manual();
        InboundFrameGuard guard = new InboundFrameGuard(1000, 3, clock);
        guard.check("a");
        guard.check("b");
        guard.check("c");
        assertThatThrownBy(() -> guard.check("d")).isInstanceOf(InboundFrameGuard.Rejected.class)
                .hasMessage("Too many frames");
        clock.now = clock.now.plus(Duration.ofSeconds(1));
        assertThatCode(() -> guard.check("e")).doesNotThrowAnyException();
    }
}
