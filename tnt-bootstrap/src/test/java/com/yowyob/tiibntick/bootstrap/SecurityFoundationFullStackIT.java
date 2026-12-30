package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.common.ratelimit.RateLimiter;
import com.yowyob.tiibntick.core.actor.adapter.out.auth.ActorCoreYowAuthTntAdapter;
import com.yowyob.tiibntick.core.auth.application.port.out.IYowAuthTntAdapter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Assembly of the security foundation (audit IDF-022, REA-026/SEC-013): in the real application the actor-core
 * adapter is the one in use (the no-op fallback used to win), there is one shared rate limiter, and a backend that
 * keeps presenting a wrong key is throttled.
 */
class SecurityFoundationFullStackIT extends RolesFullStackITBase {

    @Autowired IYowAuthTntAdapter yowAuth;
    @Autowired RateLimiter rateLimiter;

    @Test
    void theRealIdentityAdapterIsTheOneInUse() {
        assertThat(yowAuth).isInstanceOf(ActorCoreYowAuthTntAdapter.class);
    }

    @Test
    void aSingleRateLimiterIsShared() {
        assertThat(rateLimiter).isNotNull();
    }

    @Test
    void aBackendRepeatingAWrongKeyIsEventuallyThrottled() {
        List<Integer> statuses = new ArrayList<>();
        for (int i = 0; i < 80; i++) {
            statuses.add(web.post().uri("/api/v1/auth/login")
                    .header("X-Client-Id", "ghost-client").header("X-Api-Key", "tnt_wrong")
                    .bodyValue(java.util.Map.of("username", "a", "password", "b"))
                    .exchange().returnResult(String.class).getStatus().value());
        }
        assertThat(statuses.get(0)).isIn(401, 403);
        assertThat(statuses).contains(429);
    }
}
