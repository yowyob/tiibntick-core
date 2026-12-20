package com.yowyob.tiibntick.core.platformgateway.adapter.out.kernel;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.platformgateway.application.port.out.IKernelAuthGatewayPort;
import com.yowyob.tiibntick.core.platformgateway.domain.model.KernelApiEnvelope;
import com.yowyob.tiibntick.core.platformgateway.domain.model.KernelAuthResult;
import com.yowyob.tiibntick.core.platformgateway.domain.model.KernelRawResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Calls the Kernel's authentication HTTP surface via the shared {@code kernelWebClient}
 * bean (defined once in {@code tnt-bootstrap}'s {@code KernelBridgeConfig} — carries the
 * Core's own {@code X-Api-Key}/{@code X-Client-Id}/{@code X-Solution-Code} identity).
 *
 * <p>Never injects a Kernel Spring bean/type — only the generic {@link WebClient} (see
 * root {@code CLAUDE.md}: Kernel is HTTP-only).
 *
 * @author MANFOUO Braun
 */
public class KernelAuthGatewayAdapter implements IKernelAuthGatewayPort {

    private static final Logger log = LoggerFactory.getLogger(KernelAuthGatewayAdapter.class);

    /** How much of an unexpected Kernel body is handed back to the caller (the rest stays in the Core logs). */
    static final int EXCERPT_LENGTH = 300;
    private static final int LOGGED_LENGTH = 1000;
    static final String TENANT_HEADER = "X-Tenant-Id";

    private static final ObjectMapper LENIENT = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private final WebClient kernelWebClient;

    public KernelAuthGatewayAdapter(WebClient kernelWebClient) {
        this.kernelWebClient = kernelWebClient;
    }

    @Override
    public Mono<KernelAuthResult> invokeAuth(HttpMethod method, String kernelPath, JsonNode body, String bearerAuthorization,
                                             String tenantId) {
        WebClient.RequestBodySpec spec = kernelWebClient.method(method)
                .uri(kernelPath)
                .contentType(MediaType.APPLICATION_JSON);
        if (bearerAuthorization != null && !bearerAuthorization.isBlank()) {
            spec = spec.header(HttpHeaders.AUTHORIZATION, bearerAuthorization);
        }
        UUID tenant = tenantOrNull(method, kernelPath, tenantId);
        if (tenant != null) {
            spec = spec.header(TENANT_HEADER, tenant.toString());
        }
        WebClient.RequestHeadersSpec<?> withBody = body != null
                ? spec.body(BodyInserters.fromValue(body))
                : spec;
        return withBody.exchangeToMono(response -> response.bodyToMono(String.class)
                .defaultIfEmpty("")
                .onErrorResume(ex -> Mono.just(""))
                .map(raw -> new KernelAuthResult(response.statusCode().value(),
                        envelopeOf(method, kernelPath, response.statusCode().value(), raw))));
    }

    /**
     * Reads what the Kernel answered. The Kernel's own {@code ApiResponse} envelope is relayed as is. Anything else (a
     * gateway or framework error page such as {@code {"status":503,"error":"Service Unavailable","requestId":...}}, an
     * empty body, HTML) used to be replaced by a fixed sentence and thrown away, which left the caller and the Kernel
     * maintainer nothing to search for. It is now kept: a short excerpt goes back to the caller, the longer one to the
     * Core logs, with the HTTP status that stays in the error code ({@code KERNEL_HTTP_<status>}).
     */
    static KernelApiEnvelope envelopeOf(HttpMethod method, String kernelPath, int status, String raw) {
        boolean ok = status >= 200 && status < 300;
        String body = raw == null ? "" : raw;
        if (body.isBlank()) {
            if (ok) {
                return new KernelApiEnvelope(true, null, null, null, null);
            }
            log.warn("Kernel {} {} answered HTTP {} with an empty body", method, kernelPath, status);
            return new KernelApiEnvelope(false, null,
                    "Kernel answered HTTP " + status + " with an empty body", "KERNEL_HTTP_" + status, null);
        }
        try {
            JsonNode tree = LENIENT.readTree(body);
            if (tree != null && tree.isObject() && tree.has("success")) {
                return LENIENT.treeToValue(tree, KernelApiEnvelope.class);
            }
        } catch (Exception ignored) {
            // not the Kernel's envelope: handled below
        }
        log.warn("Kernel {} {} answered HTTP {} with a body that is not its usual envelope: {}",
                method, kernelPath, status, excerpt(body, LOGGED_LENGTH));
        return new KernelApiEnvelope(false, null,
                "Kernel answered HTTP " + status + " with an unexpected response: " + excerpt(body, EXCERPT_LENGTH),
                ok ? "KERNEL_UNEXPECTED_RESPONSE" : "KERNEL_HTTP_" + status, null);
    }

    /**
     * The caller's {@code X-Tenant-Id}, if it is a UUID. The Kernel scopes its public auth routes (OTP delivery, login,
     * sign-up, ...) with it; the shared {@code kernelWebClient} does not carry one. Anything else is not forwarded and
     * is logged without its value. Absent stays absent: the Kernel keeps the decision of a fallback.
     */
    static UUID tenantOrNull(HttpMethod method, String kernelPath, String tenantId) {
        if (tenantId == null || tenantId.isBlank()) {
            return null;
        }
        try {
            UUID parsed = UUID.fromString(tenantId.trim());
            if (parsed.toString().equalsIgnoreCase(tenantId.trim())) {
                return parsed;
            }
        } catch (IllegalArgumentException ignored) {
            // logged below
        }
        log.warn("Kernel {} {}: the caller's X-Tenant-Id is not a UUID, it is not forwarded", method, kernelPath);
        return null;
    }

    /** One line, without control characters, cut at {@code max} characters. */
    static String excerpt(String body, int max) {
        String oneLine = body.replaceAll("\\p{Cntrl}+", " ").replaceAll("\\s{2,}", " ").trim();
        return oneLine.length() <= max ? oneLine : oneLine.substring(0, max) + "...";
    }

    @Override
    public Mono<KernelRawResponse> invokeOidc(HttpMethod method, String kernelPath, MediaType contentType, byte[] body, String bearerAuthorization) {
        WebClient.RequestBodySpec spec = kernelWebClient.method(method).uri(kernelPath);
        if (contentType != null) {
            spec = spec.contentType(contentType);
        }
        if (bearerAuthorization != null && !bearerAuthorization.isBlank()) {
            spec = spec.header(HttpHeaders.AUTHORIZATION, bearerAuthorization);
        }
        WebClient.RequestHeadersSpec<?> withBody = (body != null && body.length > 0)
                ? spec.body(BodyInserters.fromValue(body))
                : spec;
        return withBody.exchangeToMono(response -> response.bodyToMono(byte[].class)
                .defaultIfEmpty(new byte[0])
                .map(bytes -> new KernelRawResponse(
                        response.statusCode().value(),
                        response.headers().contentType().orElse(MediaType.APPLICATION_JSON),
                        bytes)));
    }
}
