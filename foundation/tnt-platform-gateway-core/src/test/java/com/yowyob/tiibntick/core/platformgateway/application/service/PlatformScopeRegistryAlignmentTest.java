package com.yowyob.tiibntick.core.platformgateway.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.yowyob.tiibntick.common.security.PermissionMatcher;
import com.yowyob.tiibntick.core.platformgateway.adapter.in.web.PlatformScopeAuthorizationManager;
import com.yowyob.tiibntick.core.platformgateway.config.TntPlatformGatewaySecurityConfig;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** IDF-005: every scope the platform chain asks for can be granted through the registry, not only through {@code *}. */
@DisplayName("Platform scope registry follows the platform security chain")
class PlatformScopeRegistryAlignmentTest {

    private final PlatformScopeRegistry registry = new PlatformScopeRegistry();

    @Test
    @DisplayName("each scope required by the chain is a valid scope of the registry")
    void everyChainScopeIsGrantable() {
        for (PlatformScopeAuthorizationManager.Scope scope : TntPlatformGatewaySecurityConfig.PLATFORM_CHAIN_SCOPES) {
            assertThat(registry.isValidScope(scope.resource() + ":" + scope.action()))
                    .as("scope %s:%s is known by the registry", scope.resource(), scope.action()).isTrue();
        }
    }

    @Test
    @DisplayName("MARKET:* and LINK:* open the platform routes without the global wildcard, and stay apart")
    void marketAndLinkScopesAreLeastPrivilege() {
        assertThat(registry.isValidScope("MARKET:*")).isTrue();
        assertThat(registry.isValidScope("LINK:*")).isTrue();
        assertThat(registry.isValidScope("link:*")).isTrue();
        assertThat(registry.isValidScope("DELIVERY:*")).isFalse();
        assertThat(PermissionMatcher.matchesAny(Set.of("MARKET:*"), "MARKET", "*")).isTrue();
        assertThat(PermissionMatcher.matchesAny(Set.of("MARKET:*"), "LINK", "*")).isFalse();
        assertThat(PermissionMatcher.matchesAny(Set.of("MARKET:*"), "AUTH", "*")).isFalse();
    }
}
