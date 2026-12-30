package com.yowyob.tiibntick.core.legacydocuments.adapter.out.kernel;

import com.fasterxml.jackson.databind.JsonNode;
import com.yowyob.tiibntick.core.legacydocuments.application.port.out.IKernelLegacyDocumentGatewayPort;
import com.yowyob.tiibntick.core.legacydocuments.domain.model.KernelApiEnvelope;
import com.yowyob.tiibntick.core.legacydocuments.domain.model.KernelDocumentResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

/**
 * Calls the Kernel's {@code billing-legacy-documents-controller} HTTP surface via the
 * shared {@code kernelWebClient} bean (defined once in {@code tnt-bootstrap}'s
 * {@code KernelBridgeConfig} — carries the Core's own {@code X-Api-Key}/{@code X-Client-Id}/
 * {@code X-Solution-Code} identity, same as every other Kernel adapter in this repo).
 *
 * <p>Never injects a Kernel Spring bean/type — only the generic {@link WebClient} (see
 * root {@code CLAUDE.md}: Kernel is HTTP-only).
 *
 * @author MANFOUO Braun
 */
@Component
public class KernelLegacyDocumentGatewayAdapter implements IKernelLegacyDocumentGatewayPort {

    /** What the proxy accepts to forward (decision D-382, audit BOOT-011 / BIL-025). */
    static final int DEFAULT_MAX_BODY_BYTES = 1_048_576;
    static final long DEFAULT_TIMEOUT_MS = 20_000;

    private final WebClient kernelWebClient;
    private final int maxBodyBytes;
    private final java.time.Duration timeout;

    public KernelLegacyDocumentGatewayAdapter(WebClient kernelWebClient) {
        this(kernelWebClient, DEFAULT_MAX_BODY_BYTES, DEFAULT_TIMEOUT_MS);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public KernelLegacyDocumentGatewayAdapter(
            @Qualifier("kernelWebClient") WebClient kernelWebClient,
            @org.springframework.beans.factory.annotation.Value("${tnt.kernel.proxy.max-body-bytes:1048576}") int maxBodyBytes,
            @org.springframework.beans.factory.annotation.Value("${tnt.kernel.proxy.timeout-ms:20000}") long timeoutMs) {
        this.kernelWebClient = kernelWebClient;
        this.maxBodyBytes = maxBodyBytes;
        this.timeout = java.time.Duration.ofMillis(timeoutMs);
    }

    @Override
    public Mono<KernelDocumentResult> invoke(HttpMethod method, String kernelPath, MultiValueMap<String, String> queryParams,
                                              JsonNode body, String bearerAuthorization) {
        return requireSafeCall(kernelPath, bearerAuthorization)
                .then(requireBodyWithinLimit(body))
                .then(Mono.defer(() -> doInvoke(method, kernelPath, queryParams, body, bearerAuthorization)
                        .timeout(timeout)
                        .onErrorMap(java.util.concurrent.TimeoutException.class,
                                e -> new org.springframework.web.server.ResponseStatusException(
                                        org.springframework.http.HttpStatus.GATEWAY_TIMEOUT,
                                        "The Kernel did not answer in time"))));
    }

    /**
     * Audit 2026-12-25 (SEC-019, BOOT-011): the path is built from the URL by concatenation, so it is checked here, at
     * the only place that reaches the Kernel — no traversal, no encoded separators, no template — and the caller's own
     * bearer is mandatory: the Kernel decides with the caller's rights, never with the Core's service identity alone.
     */
    private static final java.util.regex.Pattern SAFE_PATH = java.util.regex.Pattern.compile("^/[A-Za-z0-9._~:/-]*$");

    /** A body over the limit is refused with a 413 before anything is sent to the Kernel (D-382). */
    private Mono<Void> requireBodyWithinLimit(JsonNode body) {
        if (body != null && body.toString().length() > maxBodyBytes) {
            return Mono.error(new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.PAYLOAD_TOO_LARGE, "The request body is too large"));
        }
        return Mono.empty();
    }

    static Mono<Void> requireSafeCall(String kernelPath, String bearerAuthorization) {
        // D-382: a user token ("Bearer <jwt>") is mandatory — never a call under the Core's service identity alone
        if (bearerAuthorization == null || !bearerAuthorization.startsWith("Bearer ")
                || bearerAuthorization.substring(7).isBlank()) {
            return Mono.error(new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED, "The caller's own token is required"));
        }
        if (kernelPath == null || !kernelPath.startsWith("/") || kernelPath.contains("..") || kernelPath.contains("//")
                || !SAFE_PATH.matcher(kernelPath).matches()
                || kernelPath.chars().anyMatch(c -> c <= 0x20 || c == 0x7F || "\\%?#{}".indexOf(c) >= 0)) {
            return Mono.error(new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "Invalid identifier in the path"));
        }
        return Mono.empty();
    }

    private Mono<KernelDocumentResult> doInvoke(HttpMethod method, String kernelPath, MultiValueMap<String, String> queryParams,
                                         JsonNode body, String bearerAuthorization) {
        WebClient.RequestBodySpec spec = kernelWebClient.method(method)
                .uri(uriBuilder -> uriBuilder.path(kernelPath).queryParams(queryParams).build())
                .contentType(MediaType.APPLICATION_JSON);
        if (bearerAuthorization != null && !bearerAuthorization.isBlank()) {
            spec = spec.header(HttpHeaders.AUTHORIZATION, bearerAuthorization);
        }
        WebClient.RequestHeadersSpec<?> withBody = body != null
                ? spec.body(BodyInserters.fromValue(body))
                : spec;
        return withBody.exchangeToMono(response -> response.bodyToMono(KernelApiEnvelope.class)
                .defaultIfEmpty(new KernelApiEnvelope(
                        response.statusCode().is2xxSuccessful(), null, null, null, null))
                .map(envelope -> new KernelDocumentResult(response.statusCode().value(), envelope))
                .onErrorResume(ex -> Mono.just(new KernelDocumentResult(
                        response.statusCode().value(),
                        new KernelApiEnvelope(false, null,
                                "Kernel returned a non-JSON or unexpected response body",
                                "KERNEL_HTTP_" + response.statusCode().value(), null)))));
    }
}
