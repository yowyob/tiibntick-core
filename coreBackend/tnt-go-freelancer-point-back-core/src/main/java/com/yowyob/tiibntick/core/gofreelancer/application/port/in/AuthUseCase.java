package com.yowyob.tiibntick.core.gofreelancer.application.port.in;

import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AuthRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AuthResponseDTO;
import com.yowyob.tiibntick.core.auth.domain.model.TntTokenPair;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import reactor.core.publisher.Mono;

/**
 * Inbound port for authentication use cases.
 * Defines the contract that the REST adapter uses to interact with the domain.
 */
public interface AuthUseCase {

    Mono<AuthResponseDTO> login(AuthRequestDTO request);

    /**
     * Ends the session (decision D-385, audit IDF-M-002): the Kernel revokes the refresh token (and the session behind
     * the access token), and the permission caches of the person are emptied on every instance. The client keys of
     * the platform are not touched.
     *
     * @param refreshToken the refresh token to revoke; {@code null} when the client only has its access token
     */
    Mono<Void> logout(TntUserIdentity user, String accessToken, String refreshToken);

    /**
     * Exchanges a valid refresh token for a new access+refresh token pair.
     */
    Mono<TntTokenPair> refresh(String refreshToken);

    /**
     * Returns the profile of the currently authenticated user.
     */
    Mono<AuthResponseDTO> me(TntUserIdentity currentUser);
}
