package com.yowyob.tiibntick.core.linkback.adapter.in.web.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.common.api.ApiResponse;
import com.yowyob.tiibntick.common.api.ErrorDetail;
import com.yowyob.tiibntick.common.security.PermissionMatcher;
import com.yowyob.tiibntick.core.platformgateway.application.service.PlatformClientAuditRecorder;
import com.yowyob.tiibntick.core.platformgateway.application.service.PlatformClientAuthenticationService;
import com.yowyob.tiibntick.core.platformgateway.domain.exception.TntPlatformGatewayException;
import com.yowyob.tiibntick.core.platformgateway.domain.model.AuditOutcome;
import com.yowyob.tiibntick.core.platformgateway.domain.model.PlatformClientApplication;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Requires the calling platform backend to present a valid {@code X-Client-Id}/{@code X-Api-Key}
 * pair granted the {@code LINK:*} scope, on every {@code /api/v1/platform/link/**} request.
 *
 * <p><b>Why this is not {@code PlatformApiKeyWebFilter}.</b> That filter writes a
 * {@code PlatformClientAuthenticationToken} into the reactive security context. On the Link chain the
 * end user's JWT must be the authentication the controllers see ({@code @CurrentUser} reads tenant, actor and
 * user ids from it), and the JWT filter would overwrite that token — losing the client's scopes before the
 * authorization step. This filter therefore does the same check by delegating to the same
 * {@link PlatformClientAuthenticationService} (no re-implementation of key matching, hashing, caching or
 * suspension rules) and the same {@link PermissionMatcher} wildcard semantics, but only records the verified
 * client as an exchange attribute and never touches the security context.
 *
 * <p>Every attempt is recorded through {@link PlatformClientAuditRecorder}, like the gateway's own chain.
 *
 * @author MANFOUO Braun
 */
public class LinkPlatformKeyWebFilter implements WebFilter {

    /** Exchange attribute holding the verified {@link PlatformClientApplication}. */
    public static final String CLIENT_ATTRIBUTE = "tnt.link.platformClient";

    static final String REQUIRED_RESOURCE = "LINK";
    static final String REQUIRED_ACTION = "*";

    private final PlatformClientAuthenticationService authenticationService;
    private final PlatformClientAuditRecorder auditRecorder;
    private final ObjectMapper objectMapper;

    public LinkPlatformKeyWebFilter(
            PlatformClientAuthenticationService authenticationService,
            PlatformClientAuditRecorder auditRecorder,
            ObjectMapper objectMapper) {
        this.authenticationService = authenticationService;
        this.auditRecorder = auditRecorder;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        // CORS pre-flight carries no credentials by definition; nothing to protect behind it.
        if (HttpMethod.OPTIONS.equals(exchange.getRequest().getMethod())) {
            return chain.filter(exchange);
        }
        String clientId = exchange.getRequest().getHeaders().getFirst("X-Client-Id");
        String apiKey = exchange.getRequest().getHeaders().getFirst("X-Api-Key");
        Audit audit = Audit.of(exchange, clientId);

        // The error handling sits BEFORE flatMap on purpose: an exception raised further down the chain
        // (a controller, another filter) must never be mistaken for a credential failure.
        return authenticationService.authenticate(clientId, apiKey)
                .map(Optional::of)
                .onErrorResume(TntPlatformGatewayException.class, ex -> Mono.just(Optional.empty()))
                .flatMap(authenticated -> authenticated
                        .map(client -> proceed(exchange, chain, client, audit))
                        .orElseGet(() -> rejectUnauthorized(exchange, audit)));
    }

    private Mono<Void> proceed(ServerWebExchange exchange, WebFilterChain chain,
                               PlatformClientApplication client, Audit audit) {
        if (!PermissionMatcher.matchesAny(client.scopes(), REQUIRED_RESOURCE, REQUIRED_ACTION)) {
            auditRecorder.record(client.id(), audit.clientId, audit.endpoint, audit.method,
                    AuditOutcome.FORBIDDEN_SCOPE, audit.ip, audit.userAgent);
            return write(exchange, HttpStatus.FORBIDDEN, "PLATFORM_FORBIDDEN",
                    "This platform client is not granted the LINK scope");
        }
        auditRecorder.record(client.id(), audit.clientId, audit.endpoint, audit.method,
                AuditOutcome.SUCCESS, audit.ip, audit.userAgent);
        exchange.getAttributes().put(CLIENT_ATTRIBUTE, client);
        return chain.filter(exchange);
    }

    private Mono<Void> rejectUnauthorized(ServerWebExchange exchange, Audit audit) {
        AuditOutcome outcome = (audit.clientId == null || audit.clientId.isBlank())
                ? AuditOutcome.UNKNOWN_CLIENT : AuditOutcome.INVALID_KEY;
        auditRecorder.record(null, audit.clientId, audit.endpoint, audit.method, outcome, audit.ip, audit.userAgent);
        return write(exchange, HttpStatus.UNAUTHORIZED, "PLATFORM_UNAUTHORIZED",
                "Missing or invalid X-Client-Id / X-Api-Key");
    }

    private Mono<Void> write(ServerWebExchange exchange, HttpStatus status, String code, String message) {
        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(ApiResponse.error(ErrorDetail.of(code, message), null));
        } catch (Exception e) {
            bytes = "{\"status\":\"ERROR\"}".getBytes(StandardCharsets.UTF_8);
        }
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        DataBufferFactory bufferFactory = exchange.getResponse().bufferFactory();
        return exchange.getResponse().writeWith(Mono.just(bufferFactory.wrap(bytes)));
    }

    /** What the audit log records about the request, captured once. */
    private record Audit(String clientId, String endpoint, String method, String ip, String userAgent) {
        static Audit of(ServerWebExchange exchange, String clientId) {
            var request = exchange.getRequest();
            return new Audit(
                    clientId,
                    request.getPath().value(),
                    request.getMethod() != null ? request.getMethod().name() : "UNKNOWN",
                    resolveIp(exchange),
                    request.getHeaders().getFirst(HttpHeaders.USER_AGENT));
        }

        private static String resolveIp(ServerWebExchange exchange) {
            String forwarded = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            InetSocketAddress remote = exchange.getRequest().getRemoteAddress();
            return remote != null && remote.getAddress() != null ? remote.getAddress().getHostAddress() : null;
        }
    }
}
