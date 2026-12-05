package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.auth.application.port.in.ValidateTokenUseCase;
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

    private final ValidateTokenUseCase validateTokenUseCase;
    private final WebClient.Builder    webClientBuilder;
    private final GofpUserRepository   gofpUserRepository;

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
                .doOnError(e -> log.warn("Login failed for {}: {}", request.getEmail(), e.getMessage()));
    }

    @Override
    public Mono<Void> logout(String token) {
        return Mono.fromCallable(() -> validateTokenUseCase.isValid(token)).then();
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
                    dto.setEmail(user.getEmail());
                    dto.setPhone(user.getPhone());
                    dto.setIsActive(user.getIsActive());
                    dto.setRole(user.getRole());
                    dto.setUserType(user.getRole());
                    return dto;
                })
                .switchIfEmpty(Mono.error(new IllegalArgumentException(
                        "User not found for userId: " + currentUser.userId())));
    }
}
