package com.yowyob.tiibntick.core.notify.application.service.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.application.service.engine.SendPolicy.Action;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Sobriety policy: quiet hours, hourly cap, burst grouping, never for critical messages")
class SendPolicyTest {

    private final NotifySettings s = NotifySettings.defaults(); // quiet 22h-6h Africa/Douala (UTC+1), cap 20, burst 3/300 s
    private static final Instant NOON = Instant.parse("2026-12-24T11:00:00Z");   // 12:00 in Douala
    private static final Instant NIGHT = Instant.parse("2026-12-24T22:30:00Z");  // 23:30 in Douala

    @Test
    @DisplayName("an ordinary message in daytime goes out at once")
    void daytime() {
        assertThat(SendPolicy.decide(s, Kind.INFO, false, NOON, 0, 0).action()).isEqualTo(Action.SEND_NOW);
    }

    @Test
    @DisplayName("during the quiet hours an info message is held until they end, in the configured zone")
    void quiet() {
        var d = SendPolicy.decide(s, Kind.INFO, false, NIGHT, 0, 0);
        assertThat(d.action()).isEqualTo(Action.HOLD);
        assertThat(d.reason()).isEqualTo("QUIET_HOURS");
        assertThat(d.availableAt()).isEqualTo(Instant.parse("2026-12-25T05:00:00Z")); // 06:00 in Douala
    }

    @Test
    @DisplayName("critical messages, secrets and bypass rules are never held, capped nor grouped")
    void immune() {
        for (Kind k : new Kind[] {Kind.CRITICAL, Kind.SECRET}) {
            assertThat(SendPolicy.decide(s, k, false, NIGHT, 999, 999).action()).isEqualTo(Action.SEND_NOW);
        }
        assertThat(SendPolicy.decide(s, Kind.INFO, true, NIGHT, 999, 999).action()).isEqualTo(Action.SEND_NOW);
    }

    @Test
    @DisplayName("past the hourly cap the message waits for the next hour")
    void cap() {
        var d = SendPolicy.decide(s, Kind.IMPORTANT, false, NOON.plusSeconds(600), 20, 0);
        assertThat(d.action()).isEqualTo(Action.HOLD);
        assertThat(d.reason()).isEqualTo("HOURLY_CAP");
        assertThat(d.availableAt()).isEqualTo(Instant.parse("2026-12-24T12:00:00Z"));
        assertThat(SendPolicy.decide(s, Kind.IMPORTANT, false, NOON, 19, 0).action()).isEqualTo(Action.SEND_NOW);
    }

    @Test
    @DisplayName("the third identical message within the window is grouped for the digest")
    void burst() {
        assertThat(SendPolicy.decide(s, Kind.INFO, false, NOON, 2, 2).action()).isEqualTo(Action.SEND_NOW);
        var d = SendPolicy.decide(s, Kind.INFO, false, NOON, 3, 3);
        assertThat(d.action()).isEqualTo(Action.GROUP);
        assertThat(d.availableAt()).isEqualTo(NOON.plusSeconds(300));
    }

    @Test
    @DisplayName("zero switches the cap and the grouping off, and equal start and end hours mean no quiet hours")
    void switchedOff() {
        var off = new NotifySettings(true, java.util.Set.of(), true, 7, 7, "Africa/Douala", 0, 0, 0, 30, 6, 30, 30, 10);
        assertThat(SendPolicy.decide(off, Kind.INFO, false, NIGHT, 1000, 1000).action()).isEqualTo(Action.SEND_NOW);
    }

    @Test
    @DisplayName("retry delay doubles from the base and stops at one hour")
    void backoff() {
        assertThat(SendPolicy.backoffSeconds(s, 1)).isEqualTo(30);
        assertThat(SendPolicy.backoffSeconds(s, 2)).isEqualTo(60);
        assertThat(SendPolicy.backoffSeconds(s, 3)).isEqualTo(120);
        assertThat(SendPolicy.backoffSeconds(s, 30)).isEqualTo(3600);
    }
}
