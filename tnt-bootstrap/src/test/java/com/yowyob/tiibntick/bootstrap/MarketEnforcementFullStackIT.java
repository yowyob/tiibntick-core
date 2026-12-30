package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketListingUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageProviderReviewUseCase;
import com.yowyob.tiibntick.core.roles.domain.exception.TntRoleException;
import com.yowyob.tiibntick.core.sync.application.port.out.IOfflineOperationApplier;
import com.yowyob.tiibntick.core.sync.application.port.out.OfflineOperationRejectedException;
import com.yowyob.tiibntick.core.sync.domain.model.OfflineOperation;
import com.yowyob.tiibntick.core.sync.domain.model.enums.OfflineOpType;
import com.yowyob.tiibntick.core.sync.domain.model.OfflineOpId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Market moderation on the real application context (proxies, aspect and role evaluator as wired in production).
 *
 * <p>The platform routes ({@code /api/v1/platform/market/**}) are only reachable with a platform client key (scope
 * {@code MARKET:*}); the administration routes ({@code /api/v1/admin/market/**}) with an end-user token. Both, and the
 * offline synchronisation, end in the same use cases, so the decision is taken there: this IT calls the beans the way
 * those entry points do, as a signed-in user without the permission and as a platform administrator.
 */
@DisplayName("Market — moderation is reserved to moderators, on every entry point")
class MarketEnforcementFullStackIT extends RolesFullStackITBase {

    @Autowired IManageMarketListingUseCase listings;
    @Autowired IManageProviderReviewUseCase reviews;
    @Autowired List<IOfflineOperationApplier> appliers;

    private static Context signedIn(String... authorities) {
        var auth = new TestingAuthenticationToken("user", "n/a", authorities);
        auth.setAuthenticated(true);
        return ReactiveSecurityContextHolder.withAuthentication(auth);
    }

    private static Context signedInAs(UUID user) {
        var auth = new TestingAuthenticationToken(user.toString(), "n/a");
        auth.setAuthenticated(true);
        return ReactiveSecurityContextHolder.withAuthentication(auth);
    }

    private static final Context NOBODY = signedIn();
    private static final Context ADMINISTRATOR = signedIn("ROLE_TNT_ADMIN");

    private static void refused(Supplier<Mono<?>> call) {
        assertThatThrownBy(() -> call.get().contextWrite(NOBODY).block(WAIT))
                .isInstanceOf(TntRoleException.class).hasMessageContaining("market-moderation-admin");
    }

    @Test
    @DisplayName("a signed-in user without the permission is refused on every moderation use case")
    void signedInUserIsRefused() {
        UUID id = UUID.randomUUID();
        UUID someone = UUID.randomUUID();
        String tenant = TENANT.toString();
        refused(() -> listings.approveListing(id, someone, tenant));
        refused(() -> listings.rejectListing(id, someone, "no", tenant));
        refused(() -> listings.suspendListing(id, "no", tenant));
        refused(() -> listings.getListingsPendingModeration(tenant).collectList());
        refused(() -> reviews.approveReview(id, someone, tenant));
        refused(() -> reviews.rejectReview(id, someone, "no", tenant));
        refused(() -> reviews.flagReview(id, "no", tenant));
        refused(() -> reviews.getPendingModerationReviews(tenant).collectList());
    }

    @Test
    @DisplayName("a platform administrator gets past the guard (the unknown listing is a business error, not a refusal)")
    void administratorIsNotRefused() {
        UUID id = UUID.randomUUID();
        assertThatThrownBy(() -> listings.approveListing(id, UUID.randomUUID(), TENANT.toString())
                .contextWrite(ADMINISTRATOR).block(WAIT))
                .isNotInstanceOf(TntRoleException.class);
        assertThat(listings.getListingsPendingModeration(TENANT.toString()).collectList()
                .contextWrite(ADMINISTRATOR).block(WAIT)).isNotNull();
    }

    @Test
    @DisplayName("the offline synchronisation cannot approve, reject or flag for a caller without the permission")
    void offlineModerationIsRefused() {
        IOfflineOperationApplier market = appliers.stream().filter(a -> a.supports("MARKET_LISTING")).findFirst()
                .orElseThrow(() -> new AssertionError("no Market offline applier registered"));
        UUID user = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        for (String[] op : new String[][]{
                {"MARKET_LISTING", "APPROVE_LISTING", "{\"id\":\"%1$s\",\"actorId\":\"%2$s\",\"tenantId\":\"%3$s\"}"},
                {"MARKET_LISTING", "REJECT_LISTING",
                        "{\"id\":\"%1$s\",\"actorId\":\"%2$s\",\"reason\":\"no\",\"tenantId\":\"%3$s\"}"},
                {"MARKET_PROVIDER_REVIEW", "APPROVE_REVIEW",
                        "{\"id\":\"%1$s\",\"actorId\":\"%2$s\",\"tenantId\":\"%3$s\"}"},
                {"MARKET_PROVIDER_REVIEW", "FLAG_REVIEW", "{\"id\":\"%1$s\",\"reason\":\"no\",\"tenantId\":\"%3$s\"}"}}) {
            String payload = "{\"commandName\":\"" + op[1] + "\",\"command\":"
                    + op[2].formatted(target, user, TENANT) + "}";
            OfflineOperation offline = new OfflineOperation(OfflineOpId.generate(), user.toString(), TENANT.toString(),
                    "it-device", OfflineOpType.MARKET_COMMAND, op[0], target.toString(), payload,
                    LocalDateTime.now(), 1);
            assertThatThrownBy(() -> market.apply(offline).contextWrite(signedInAs(user)).block(WAIT))
                    .as(op[1]).isInstanceOf(OfflineOperationRejectedException.class)
                    .hasMessageContaining("market-moderation-admin")
                    .satisfies(e -> assertThat(((OfflineOperationRejectedException) e).code()).isEqualTo("ROLE_FORBIDDEN"));
        }
    }
}
