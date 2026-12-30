package com.yowyob.tiibntick.core.agency.org.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.ServerSocket;
import java.net.Socket;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

@DisplayName("Agency → Core HTTP client limits (LMA-027)")
class AgencyPlatformClientTimeoutTest {

    @Test
    @DisplayName("a Core that accepts the connection and never answers is given up on after the response timeout")
    void silentCoreIsGivenUpOn() throws Exception {
        try (ServerSocket silent = new ServerSocket(0)) {
            AtomicReference<Socket> accepted = new AtomicReference<>();
            Thread acceptor = new Thread(() -> {
                try {
                    accepted.set(silent.accept());
                } catch (Exception ignored) {
                    // closed at the end of the test
                }
            });
            acceptor.setDaemon(true);
            acceptor.start();

            WebClient client = WebClient.builder()
                    .clientConnector(AgencyPlatformClientConfig.connector(500, 1_000))
                    .baseUrl("http://127.0.0.1:" + silent.getLocalPort()).build();
            long start = System.nanoTime();
            Throwable failure = null;
            try {
                client.get().uri("/api/v1/billing/invoices/x/pdf").retrieve().bodyToMono(String.class).block(Duration.ofSeconds(15));
            } catch (Throwable t) {
                failure = t;
            }
            long elapsedMs = (System.nanoTime() - start) / 1_000_000;

            assertThat(failure).as("the call must fail instead of hanging").isNotNull();
            assertThat(elapsedMs).isLessThan(8_000);
            if (accepted.get() != null) {
                accepted.get().close();
            }
        }
    }

    @Test
    @DisplayName("the defaults are bounded")
    void defaultsAreBounded() {
        assertThat(AgencyPlatformClientConfig.DEFAULT_CONNECT_TIMEOUT_MS).isBetween(1_000, 10_000);
        assertThat(AgencyPlatformClientConfig.DEFAULT_RESPONSE_TIMEOUT_MS).isBetween(5_000, 60_000);
    }
}
