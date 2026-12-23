package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.core.marketback.application.security.MarketProviderRoleGrants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.TestPropertySource;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * D-231 on the real application: the Market backend calls {@code /api/v1/platform/market/**} with its client key and
 * forwards the person's token. The person's role permissions apply ({@code identified} mode); a call without a person
 * is the backend's own call and is never refused by a per-user permission; the client key itself is still checked first.
 */
@DisplayName("Market — the end user forwarded by the Market backend")
@TestPropertySource(properties = "tnt.market.permissions.mode=identified")
class MarketEndUserFullStackIT extends MarketPlatformITBase {

    @Autowired MarketProviderRoleGrants providerRoles;
    @Autowired com.yowyob.tiibntick.core.marketback.application.security.MarketAccess access;

    @Test
    @DisplayName("a call with no person is the backend's own call: the per-user permission does not refuse it")
    void noPersonIsNotRefused() {
        unpublish(null, apiKey).expectStatus().value(s -> assertThat(s).isNotIn(401, 403));
    }

    @Test
    @DisplayName("a forwarded person without the permission is refused (403), with it they pass, whoever the backend is")
    void forwardedPersonIsEvaluated() {
        UUID plain = UUID.randomUUID();
        unpublish(tokenWith(plain, "announcement:create"), apiKey).expectStatus().isForbidden();
        unpublish(tokenWith(UUID.randomUUID(), "market-listing:write"), apiKey).expectStatus().value(s -> assertThat(s).isNotIn(401, 403));
        // buyer side: any identified account may buy, and is enrolled as CLIENT the first time (D-233)
        UUID buyer = UUID.randomUUID();
        cancelOrder(tokenWith(buyer, "announcement:create")).expectStatus().value(s -> assertThat(s).isNotIn(401, 403));
        assertThat(roleRows(buyer, "CLIENT")).isEqualTo(1);
        // a buyer permission does not open the provider side
        unpublish(tokenWith(buyer, "market-order:create"), apiKey).expectStatus().isForbidden();
        assertThat(roleRows(buyer, "MARKET_PROVIDER")).isZero();
    }

    private long roleRows(UUID user, String role) {
        return db.sql("SELECT count(*) AS n FROM tnt_user_role_assignments a JOIN tnt_roles r ON r.id = a.role_id "
                        + "WHERE a.user_id = :u AND r.code = :c").bind("u", user).bind("c", role)
                .fetch().one().map(m -> ((Number) m.get("n")).longValue()).block(WAIT);
    }

    @Test
    @DisplayName("an invalid forwarded token is ignored (the backend's call stays), a wrong client key is still 401")
    void tokenAndKeyAreChecked() {
        unpublish("forged-token", apiKey).expectStatus().value(s -> assertThat(s).isNotIn(401, 403));
        unpublish(tokenWith(UUID.randomUUID(), "market-listing:write"), "tnt_wrong").expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("a platform administrator holds every Market permission; a person without a role holds none")
    void administratorPasses() {
        UUID person = UUID.randomUUID();
        var admin = new TestingAuthenticationToken(person.toString(), "n/a", "ROLE_TNT_ADMIN", "TENANT_" + TENANT);
        admin.setAuthenticated(true);
        access.requireMarketPermission("market-listing", "write")
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(admin)).block(WAIT);
        access.requireMarketPermission("market-order", "create")
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(admin)).block(WAIT);

        var nobody = new TestingAuthenticationToken(UUID.randomUUID().toString(), "n/a", "TENANT_" + TENANT);
        nobody.setAuthenticated(true);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> access.requireMarketPermission("market-listing", "write")
                        .contextWrite(ReactiveSecurityContextHolder.withAuthentication(nobody)).block(WAIT))
                .isInstanceOf(com.yowyob.tiibntick.core.roles.domain.exception.TntRoleException.class);
    }

    @Test
    @DisplayName("creating a first listing makes the person a provider (once), and the role then opens the provider functions")
    void firstListingMakesAProvider() {
        UUID person = UUID.randomUUID();
        var auth = new TestingAuthenticationToken(person.toString(), "n/a", "TENANT_" + TENANT);
        auth.setAuthenticated(true);
        providerRoles.grantToCurrentUser(TENANT.toString()).contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth)).block(WAIT);
        providerRoles.grantToCurrentUser(TENANT.toString()).contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth)).block(WAIT);
        Long assigned = db.sql("SELECT count(*) AS n FROM tnt_user_role_assignments a JOIN tnt_roles r ON r.id = a.role_id "
                        + "WHERE a.user_id = :u AND r.code = 'MARKET_PROVIDER'").bind("u", person)
                .fetch().one().map(m -> ((Number) m.get("n")).longValue()).block(WAIT);
        assertThat(assigned).isEqualTo(1);
        // no person, no grant
        providerRoles.grantToCurrentUser(TENANT.toString()).block(WAIT);
        // the person, whose token carries no Market permission, now passes the provider guard through the role
        unpublish(tokenWith(person, "announcement:create"), apiKey).expectStatus().value(s -> assertThat(s).isNotIn(401, 403));
    }
}
