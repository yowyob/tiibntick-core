package com.yowyob.tiibntick.core.marketback.application.security;

import com.yowyob.tiibntick.core.auth.application.port.in.ResolveCurrentUserUseCase;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.roles.application.service.TntPermissionEvaluator;
import com.yowyob.tiibntick.core.roles.domain.exception.TntRoleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** D-231: per-user Market permissions, their modes, and the aspect that applies them to reactive methods. */
@DisplayName("MarketAccess — per-user Market permissions")
class MarketAccessTest {

    private ResolveCurrentUserUseCase users;
    private TntPermissionEvaluator evaluator;
    private MarketEnrollment enrollment;

    @BeforeEach
    void setUp() {
        users = mock(ResolveCurrentUserUseCase.class);
        evaluator = mock(TntPermissionEvaluator.class);
        enrollment = mock(MarketEnrollment.class);
        when(enrollment.enroll(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(Mono.just(false));
    }

    private void caller(boolean identified, boolean holdsPermission) {
        TntSecurityContext ctx = identified
                ? TntSecurityContext.builder().userId(java.util.UUID.randomUUID()).build()
                : TntSecurityContext.anonymous();
        when(users.resolveCurrentContextOrAnonymous()).thenReturn(Mono.just(ctx));
        when(evaluator.canFromCurrentContext("market-offer", "write")).thenReturn(Mono.just(holdsPermission));
    }

    private MarketAccess access(String mode) {
        return new MarketAccess(users, evaluator, enrollment, mode);
    }

    @Test
    @DisplayName("identified mode refuses a person who lacks the permission, and lets through one who holds it")
    void identifiedModeRefusesAPersonWithoutThePermission() {
        caller(true, false);
        assertThatThrownBy(() -> access("identified").requireMarketPermission("market-offer", "write").block())
                .isInstanceOf(TntRoleException.class).hasMessageContaining("market-offer");
        caller(true, true);
        access("identified").requireMarketPermission("market-offer", "write").block();
    }

    @Test
    @DisplayName("a call with no end user (the Market backend's own call, an internal process) is never refused")
    void noEndUserIsNeverRefused() {
        caller(false, false);
        access("identified").requireMarketPermission("market-offer", "write").block();
        access("log").requireMarketPermission("market-offer", "write").block();
    }

    @Test
    @DisplayName("identified is the default, also for an unknown or missing value (fail safe); only \"log\" only logs")
    void identifiedIsTheDefault() {
        caller(true, false);
        assertThat(access(null).mode()).isEqualTo(MarketAccess.Mode.IDENTIFIED);
        assertThat(access("anything").mode()).isEqualTo(MarketAccess.Mode.IDENTIFIED);
        assertThat(access("IDENTIFIED").mode()).isEqualTo(MarketAccess.Mode.IDENTIFIED);
        assertThatThrownBy(() -> access(null).requireMarketPermission("market-offer", "write").block())
                .isInstanceOf(TntRoleException.class);
        assertThat(access(" LOG ").mode()).isEqualTo(MarketAccess.Mode.LOG);
        access("log").requireMarketPermission("market-offer", "write").block();   // logs, lets through
    }

    @Test
    @DisplayName("a person who lacks the role but is enrolled (existing provider, buyer) is let through")
    void enrolledPersonPasses() {
        caller(true, false);
        when(enrollment.enroll(org.mockito.ArgumentMatchers.eq("market-offer"), org.mockito.ArgumentMatchers.eq("write"),
                org.mockito.ArgumentMatchers.any())).thenReturn(Mono.just(true));
        access("identified").requireMarketPermission("market-offer", "write").block();
    }

    /** A bean with one guarded Mono method, one guarded Flux method and one that is not guarded. */
    static class Service {
        final AtomicInteger calls = new AtomicInteger();

        @MarketPermission(resource = "market-offer", action = "write")
        public Mono<String> write() {
            return Mono.fromSupplier(() -> { calls.incrementAndGet(); return "done"; });
        }

        @MarketPermission(resource = "market-offer", action = "write")
        public Flux<String> writeMany() {
            return Flux.defer(() -> { calls.incrementAndGet(); return Flux.just("a", "b"); });
        }

        public Mono<String> read() {
            return Mono.just("open");
        }
    }

    private Service proxied(MarketAccess access, Service target) {
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.addAspect(new MarketPermissionAspect(access));
        return factory.getProxy();
    }

    @Test
    @DisplayName("the aspect stops the method before it runs when the permission is refused (Mono and Flux)")
    void aspectGuardsReactiveMethods() {
        Service target = new Service();
        caller(true, false);
        Service guarded = proxied(access("identified"), target);
        assertThatThrownBy(() -> guarded.write().block()).isInstanceOf(TntRoleException.class);
        assertThatThrownBy(() -> guarded.writeMany().collectList().block()).isInstanceOf(TntRoleException.class);
        assertThat(target.calls.get()).as("the use case did not run").isZero();
        assertThat(guarded.read().block()).isEqualTo("open");

        caller(true, true);
        assertThat(proxied(access("identified"), target).write().block()).isEqualTo("done");
        assertThat(proxied(access("identified"), target).writeMany().collectList().block()).containsExactly("a", "b");
        assertThat(target.calls.get()).isEqualTo(2);
    }
}
