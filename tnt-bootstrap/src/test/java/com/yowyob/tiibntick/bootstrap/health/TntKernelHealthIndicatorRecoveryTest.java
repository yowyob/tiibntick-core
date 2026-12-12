package com.yowyob.tiibntick.bootstrap.health;

import com.sun.net.httpserver.HttpServer;
import com.yowyob.tiibntick.bootstrap.bridge.YowyobKernelBridge;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Health;
import org.springframework.web.reactive.function.client.WebClient;

import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The Kernel health must follow the Kernel, not the state of the first probe taken at startup.
 *
 * <p>Regression: a key-endpoint probe that failed once at boot left {@code eventBusReachable=false}
 * for the life of the process, so {@code /actuator/health} answered {@code DEGRADED} for days while
 * the Kernel was perfectly reachable.
 */
class TntKernelHealthIndicatorRecoveryTest {

    private HttpServer kernel;
    private final AtomicBoolean keysAnswer = new AtomicBoolean(true);
    private YowyobKernelBridge bridge;
    private TntKernelHealthIndicator indicator;

    @BeforeEach
    void startStubKernel() throws Exception {
        kernel = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        kernel.createContext("/.well-known/openid-configuration", ex -> reply(ex, 200));
        kernel.createContext("/.well-known/jwks.json", ex -> reply(ex, keysAnswer.get() ? 200 : 503));
        kernel.start();
        bridge = new YowyobKernelBridge("http://127.0.0.1:" + kernel.getAddress().getPort(),
                "key", "client", WebClient.builder());
        indicator = new TntKernelHealthIndicator(bridge);
    }

    @AfterEach
    void stopStubKernel() {
        kernel.stop(0);
    }

    private static void reply(com.sun.net.httpserver.HttpExchange ex, int status) throws java.io.IOException {
        byte[] body = "{}".getBytes();
        ex.sendResponseHeaders(status, body.length);
        ex.getResponseBody().write(body);
        ex.close();
    }

    private String status() {
        Health health = indicator.health().block();
        assertThat(health).isNotNull();
        return health.getStatus().getCode();
    }

    @Test
    void aProbeThatFailedAtStartupDoesNotKeepTheStatusDegraded() {
        // Startup: the key endpoint times out / fails once, exactly like the live Core did.
        keysAnswer.set(false);
        assertThat(bridge.checkKernelEventBus().block()).isFalse();
        assertThat(bridge.checkYowAuthStatus().block()).isFalse();
        assertThat(status()).isEqualTo("DEGRADED");

        // The Kernel recovers; nothing is restarted. The next health call must see it.
        keysAnswer.set(true);
        assertThat(status()).isEqualTo("UP");
        assertThat(bridge.getConnectionStatus().isFullyOperational()).isTrue();
    }

    @Test
    void aKernelThatStopsAnsweringTheKeysBecomesDegradedAgain() {
        assertThat(status()).isEqualTo("UP");
        keysAnswer.set(false);
        assertThat(status()).isEqualTo("DEGRADED");
        keysAnswer.set(true);
        assertThat(status()).isEqualTo("UP");
    }

    @Test
    void anUnreachableKernelIsDown() {
        kernel.stop(0);
        assertThat(status()).isEqualTo("DOWN");
    }
}
