package com.yowyob.tiibntick.common.net;

import java.util.Arrays;
import java.util.List;

/**
 * The address of the client of a request (audit 2026-12-25, SEC-013, BOOT-005, REA-015).
 *
 * <p>The left-most entry of {@code X-Forwarded-For} is written by the client itself: taking it lets anyone change
 * address on every call and so escape a per-address limit. Each trusted reverse proxy appends the address it saw at
 * the <em>right</em> of the header, so the real client is the {@code N}-th entry from the right, {@code N} being the
 * number of trusted proxies in front of the application ({@code tnt.network.trusted-proxies}, environment variable
 * {@code TNT_NETWORK_TRUSTED_PROXIES}, default 1). With {@code 0} the header is ignored and the socket address is used.
 */
public final class ClientAddress {

    private static final int TRUSTED_PROXIES = readTrustedProxies();

    private ClientAddress() {
    }

    public static String resolve(String forwardedFor, String remoteAddress) {
        return resolve(forwardedFor, remoteAddress, TRUSTED_PROXIES);
    }

    /** The client address of a reactive request: {@code X-Forwarded-For} read with the trusted proxies, else the socket. */
    public static String resolve(org.springframework.http.server.reactive.ServerHttpRequest request) {
        java.net.InetSocketAddress remote = request.getRemoteAddress();
        return resolve(request.getHeaders().getFirst("X-Forwarded-For"),
                remote != null && remote.getAddress() != null ? remote.getAddress().getHostAddress() : null);
    }

    public static String resolve(String forwardedFor, String remoteAddress, int trustedProxies) {
        if (trustedProxies <= 0 || forwardedFor == null || forwardedFor.isBlank()) {
            return remoteAddress;
        }
        List<String> entries = Arrays.stream(forwardedFor.split(",")).map(String::trim)
                .filter(e -> !e.isEmpty()).toList();
        if (entries.isEmpty()) {
            return remoteAddress;
        }
        // fewer entries than proxies: the header was not completed by all of them, the first is the best guess
        int index = entries.size() >= trustedProxies ? entries.size() - trustedProxies : 0;
        return entries.get(index);
    }

    private static int readTrustedProxies() {
        String value = System.getProperty("tnt.network.trusted-proxies", System.getenv("TNT_NETWORK_TRUSTED_PROXIES"));
        if (value == null || value.isBlank()) {
            return 1;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return 1;
        }
    }
}
