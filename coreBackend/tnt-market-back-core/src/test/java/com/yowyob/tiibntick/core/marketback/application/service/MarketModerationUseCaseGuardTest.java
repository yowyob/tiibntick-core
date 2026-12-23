package com.yowyob.tiibntick.core.marketback.application.service;

import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import com.yowyob.tiibntick.core.roles.adapter.in.web.TntPermissionAspect;
import com.yowyob.tiibntick.core.roles.application.port.out.ReactivePermissionResolver;
import com.yowyob.tiibntick.core.roles.application.service.TntPermissionEvaluator;
import com.yowyob.tiibntick.core.roles.application.service.TntRoleDefinitionRegistry;
import com.yowyob.tiibntick.core.roles.domain.exception.TntRoleException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import reactor.test.StepVerifier;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * The moderation of the Market (approve, reject, suspend a listing; approve, reject, flag a review; read the
 * moderation queues) is decided by the use case itself, so that every entry point is covered at once: the platform
 * routes, the administration routes and the offline synchronisation. Before this guard, the platform routes only
 * checked that the caller was signed in.
 */
@DisplayName("Market moderation use cases require market-moderation-admin")
class MarketModerationUseCaseGuardTest {

    private static final String RESOURCE = "market-moderation-admin";

    private static final List<String> LISTING_MANAGE = List.of("approveListing", "rejectListing", "suspendListing");
    private static final List<String> REVIEW_MANAGE = List.of("approveReview", "rejectReview", "flagReview");

    @Test
    @DisplayName("each moderation method carries @RequirePermission on the implementation")
    void annotationsArePresent() {
        for (String name : LISTING_MANAGE) {
            assertPermission(MarketListingApplicationService.class, name, "manage");
        }
        assertPermission(MarketListingApplicationService.class, "getListingsPendingModeration", "read");
        for (String name : REVIEW_MANAGE) {
            assertPermission(ProviderReviewApplicationService.class, name, "manage");
        }
        assertPermission(ProviderReviewApplicationService.class, "getPendingModerationReviews", "read");
    }

    @Test
    @DisplayName("a signed-in caller without the permission is refused before any repository is touched")
    void callerWithoutPermissionIsRefused() throws Exception {
        MarketListingApplicationService listings = proxy(MarketListingApplicationService.class);
        ProviderReviewApplicationService reviews = proxy(ProviderReviewApplicationService.class);
        UUID id = UUID.randomUUID();
        UUID admin = UUID.randomUUID();

        expectRefused(listings.approveListing(id, admin, "t"), "manage");
        expectRefused(listings.rejectListing(id, admin, "no", "t"), "manage");
        expectRefused(listings.suspendListing(id, "no", "t"), "manage");
        expectRefused(reviews.approveReview(id, admin, "t"), "manage");
        expectRefused(reviews.rejectReview(id, admin, "no", "t"), "manage");
        expectRefused(reviews.flagReview(id, "no", "t"), "manage");
        StepVerifier.create(listings.getListingsPendingModeration("t").contextWrite(signedInWithoutRights()))
                .expectErrorMatches(e -> e instanceof TntRoleException && e.getMessage().contains(RESOURCE))
                .verify();
        StepVerifier.create(reviews.getPendingModerationReviews("t").contextWrite(signedInWithoutRights()))
                .expectErrorMatches(e -> e instanceof TntRoleException && e.getMessage().contains(RESOURCE))
                .verify();
    }

    private static void expectRefused(reactor.core.publisher.Mono<?> call, String action) {
        StepVerifier.create(call.contextWrite(signedInWithoutRights()))
                .expectErrorMatches(e -> e instanceof TntRoleException
                        && e.getMessage().contains(RESOURCE) && e.getMessage().contains(action))
                .verify();
    }

    private static reactor.util.context.Context signedInWithoutRights() {
        var auth = new TestingAuthenticationToken("user", "n/a", List.of());
        auth.setAuthenticated(true);
        return ReactiveSecurityContextHolder.withAuthentication(auth);
    }

    private static void assertPermission(Class<?> type, String method, String action) {
        Method m = Arrays.stream(type.getDeclaredMethods()).filter(x -> x.getName().equals(method)).findFirst()
                .orElseThrow(() -> new AssertionError(method + " not found on " + type.getSimpleName()));
        RequirePermission perm = m.getAnnotation(RequirePermission.class);
        assertThat(perm).as(type.getSimpleName() + "#" + method + " must be guarded").isNotNull();
        assertThat(perm.resource()).isEqualTo(RESOURCE);
        assertThat(perm.action()).isEqualTo(action);
    }

    /** The service built with mocks (the guard fires before any dependency is used), behind the real aspect. */
    private static <T> T proxy(Class<T> type) throws Exception {
        Constructor<?> constructor = type.getDeclaredConstructors()[0];
        Object[] args = Arrays.stream(constructor.getParameterTypes()).map(t -> mock(t)).toArray();
        @SuppressWarnings("unchecked")
        T target = (T) constructor.newInstance(args);
        TntPermissionAspect aspect = new TntPermissionAspect(new TntPermissionEvaluator(
                mock(ReactivePermissionResolver.class), new TntRoleDefinitionRegistry()));
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.setProxyTargetClass(true);
        factory.addAspect(aspect);
        return factory.getProxy();
    }
}
