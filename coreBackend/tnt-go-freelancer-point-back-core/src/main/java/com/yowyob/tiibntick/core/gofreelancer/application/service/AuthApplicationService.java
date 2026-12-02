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

    // The platform gateway's /api/v1/auth/** chain (TntPlatformGatewaySecurityConfig,
    // @Order(10)) requires a platform-client identity on every call — including this
    // one, since GOFP is itself just another caller of its own Core's gateway. These
    // match the client PlatformClientBootstrapConfig provisions in tnt_platform_clients
    // (dev only); see docs/auth/platform-client-onboarding-guide.md for the real
    // provisioning flow in staging/prod.
    @Value("${TNT_GO_CLIENT_ID:tnt-go-dev}")
    private String platformClientId;

    @Value("${TNT_GO_API_KEY:dev-go-api-key-change-in-staging-and-prod}")
    private String platformApiKey;

    @Override
    public Mono<AuthResponseDTO> login(AuthRequestDTO request) {
        return webClientBuilder.build()
                .post()
                .uri(authBaseUrl + "/api/v1/auth/login")
                .header("X-Client-Id", platformClientId)
                .header("X-Api-Key", platformApiKey)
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
                .header("X-Client-Id", platformClientId)
                .header("X-Api-Key", platformApiKey)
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
