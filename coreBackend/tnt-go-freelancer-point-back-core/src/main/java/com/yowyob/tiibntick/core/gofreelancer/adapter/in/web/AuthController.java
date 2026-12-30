package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntTokenPair;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.AuthUseCase;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AuthRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AuthResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Inbound REST adapter for authentication.
 *
 * <p>Public endpoints (no JWT required):
 * POST /api/auth/login, POST /api/auth/refresh
 *
 * <p>Protected endpoints (JWT required):
 * POST /api/auth/logout, GET /api/auth/me
 *
 * @author François-Charles ATANGA
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthUseCase authUseCase;

    @PostMapping("/login")
    public Mono<AuthResponseDTO> login(@Valid @RequestBody AuthRequestDTO request) {
        return authUseCase.login(request);
    }

    @PostMapping("/refresh")
    public Mono<ResponseEntity<TntTokenPair>> refresh(@RequestBody Map<String, String> body) {
        String refreshToken = body.get("refreshToken");
        if (refreshToken == null || refreshToken.isBlank()) {
            return Mono.just(ResponseEntity.badRequest().build());
        }
        return authUseCase.refresh(refreshToken)
                .map(ResponseEntity::ok)
                .onErrorResume(e -> Mono.just(ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()));
    }

    /**
     * Ends the session: the Kernel revokes it (the refresh token may be sent as {@code {"refreshToken": "..."}}) and the
     * permission caches of the person are emptied (D-385). 400 without a Bearer header, 502 when the Kernel refuses.
     */
    @PostMapping("/logout")
    public Mono<ResponseEntity<Void>> logout(
            @CurrentUser TntUserIdentity currentUser,
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody(required = false) Map<String, String> body) {
        if (authHeader != null && authHeader.startsWith("Bearer ") && authHeader.length() > 7) {
            String refreshToken = body == null ? null : body.get("refreshToken");
            return authUseCase.logout(currentUser, authHeader.substring(7), refreshToken)
                    .then(Mono.just(ResponseEntity.ok().<Void>build()));
        }
        return Mono.just(ResponseEntity.status(HttpStatus.BAD_REQUEST).build());
    }

    @GetMapping("/me")
    public Mono<ResponseEntity<AuthResponseDTO>> me(@CurrentUser TntUserIdentity currentUser) {
        return authUseCase.me(currentUser)
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class,
                        e -> Mono.just(ResponseEntity.notFound().build()));
    }
}
