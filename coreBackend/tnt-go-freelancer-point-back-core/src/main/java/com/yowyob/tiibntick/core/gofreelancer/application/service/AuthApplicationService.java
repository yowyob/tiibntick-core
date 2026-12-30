package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.common.logging.LogMasking;
import com.yowyob.tiibntick.core.auth.domain.model.TntTokenPair;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AuthRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AuthResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.AuthUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Application service implementing AuthUseCase.
 *
 * <p>Login, refresh and register are delegated to the Kernel (YowAuth0) via HTTP.
 * {@code me()} resolves the caller's profile from the local GofpUser store.
 *
 * @author François-Charles ATANGA
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthApplicationService implements AuthUseCase {

    /** The authentication call loops back on the application: a hung one must not hold the request (GOFP-014). */
    private static final java.time.Duration AUTH_CALL_TIMEOUT = java.time.Duration.ofSeconds(15);

    private final WebClient.Builder    webClientBuilder;
    private final GofpUserRepository   gofpUserRepository;
    private final org.springframework.beans.factory.ObjectProvider<com.yowyob.tiibntick.core.roles.application.port.out.IPermissionChangeNotifier> permissionNotifier;

    @Value("${yow.auth.base-url:http://localhost:8080}")
    private String authBaseUrl;

    // The platform gateway's /api/v1/auth/** chain (TntPlatformGatewaySecurityConfig, @Order(10)) requires a
    // platform-client identity on every call, GOFP's own included. The client is provisioned through the
    // administration API (docs/auth/platform-client-onboarding-guide.md) and its identity comes from the
    // environment: there is NO default value in the code, and a header is sent only when it is configured.
    @Value("${TNT_GO_CLIENT_ID:}")
    private String platformClientId;

    @Value("${TNT_GO_API_KEY:}")
    private String platformApiKey;

    private void platformClient(org.springframework.http.HttpHeaders headers) {
        if (platformClientId != null && !platformClientId.isBlank()) {
            headers.set("X-Client-Id", platformClientId);
        }
        if (platformApiKey != null && !platformApiKey.isBlank()) {
            headers.set("X-Api-Key", platformApiKey);
        }
    }

    @Override
    public Mono<AuthResponseDTO> login(AuthRequestDTO request) {
        return webClientBuilder.build()
                .post()
                .uri(authBaseUrl + "/api/v1/auth/login")
                .headers(this::platformClient)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(AuthResponseDTO.class)
                .timeout(AUTH_CALL_TIMEOUT)
                // the address typed is personal data: only a short fingerprint of it goes to the log (audit 2026-12-25, GOFPM-013)
                .doOnError(e -> log.warn("Login failed for {}: {}", fingerprint(request.getEmail()), LogMasking.scrubEmails(e.getMessage())));
    }

    /** Ends the Kernel session of the token. It used to only check the token and answer 200: nothing was revoked (GOFPM-013). */
    @Override
    public Mono<Void> logout(TntUserIdentity user, String accessToken, String refreshToken) {
        Map<String, String> body = refreshToken == null || refreshToken.isBlank()
                ? Map.of() : Map.of("refreshToken", refreshToken);
        Mono<Void> revoke = webClientBuilder.build()
                .post()
                .uri(authBaseUrl + "/api/v1/auth/logout")
                .headers(this::platformClient)
                .headers(h -> h.setBearerAuth(accessToken))
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .retrieve()
                .toBodilessEntity()
                .timeout(AUTH_CALL_TIMEOUT)
                .then()
                .onErrorMap(e -> !(e instanceof org.springframework.web.server.ResponseStatusException), e -> {
                    log.warn("Kernel session revocation failed: {}", e.getMessage());
                    return new org.springframework.web.server.ResponseStatusException(
                            org.springframework.http.HttpStatus.BAD_GATEWAY,
                            "The session could not be revoked at the Kernel; try again", e);
                });
        // the caches go first: whatever the Kernel answers, this process and the others stop trusting the cached rights
        return evictPermissions(user).then(revoke);
    }

    private Mono<Void> evictPermissions(TntUserIdentity user) {
        return Mono.fromRunnable(() -> {
            var notifier = permissionNotifier == null ? null : permissionNotifier.getIfAvailable();
            if (notifier != null && user != null && user.tenantId() != null && user.userId() != null) {
                notifier.notifyChanged(user.tenantId(), user.userId());
            }
        }).onErrorResume(e -> {
            log.warn("Permission cache of {} could not be emptied: {}", user == null ? null : user.userId(), e.getMessage());
            return Mono.empty();
        }).then();
    }

    static String fingerprint(String value) {
        if (value == null || value.isBlank()) {
            return "(none)";
        }
        try {
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(value.trim().toLowerCase().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest, 0, 4);
        } catch (java.security.NoSuchAlgorithmException e) {
            return "(unavailable)";
        }
    }

    @Override
    public Mono<TntTokenPair> refresh(String refreshToken) {
        return webClientBuilder.build()
                .post()
                .uri(authBaseUrl + "/api/v1/auth/refresh")
                .headers(this::platformClient)
                .bodyValue(Map.of("refreshToken", refreshToken))
                .retrieve()
                .bodyToMono(TntTokenPair.class)
                .timeout(AUTH_CALL_TIMEOUT)
                .doOnError(e -> log.warn("Token refresh failed: {}", e.getMessage()));
    }

    @Override
    public Mono<AuthResponseDTO> me(TntUserIdentity currentUser) {
        return gofpUserRepository.findByCoreUserId(currentUser.userId())
                .map(user -> {
                    AuthResponseDTO dto = new AuthResponseDTO();
                    dto.setId(user.getCoreUserId());
                    dto.setFirstName(user.getFirstName());
                    dto.setLastName(user.getLastName());
                    dto.setEmail(realEmailOrNull(user.getEmail()));
                    dto.setPhone(user.getPhone());
                    dto.setIsActive(user.getIsActive());
                    dto.setRole(user.getRole());
                    dto.setUserType(user.getRole());
                    return dto;
                })
                .switchIfEmpty(Mono.error(new IllegalArgumentException(
                        "User not found for userId: " + currentUser.userId())));
    }

    /** Suffix of the placeholder address given to an account provisioned without a known mailbox. */
    static final String PLACEHOLDER_EMAIL_SUFFIX = "@gofp.provisioned";

    /**
     * The address a screen may show: the placeholder of a provisioned account ({@code user+<id>@gofp.provisioned}) is
     * a technical value that satisfies the NOT NULL UNIQUE column, not a mailbox, so it is never sent to a client.
     */
    static String realEmailOrNull(String email) {
        return email == null || email.isBlank()
                || email.trim().toLowerCase(java.util.Locale.ROOT).endsWith(PLACEHOLDER_EMAIL_SUFFIX) ? null : email;
    }
}
