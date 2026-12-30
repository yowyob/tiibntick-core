package com.yowyob.tiibntick.core.roles.adapter.in.web;

import com.yowyob.tiibntick.core.roles.application.service.TntPermissionEvaluator;
import com.yowyob.tiibntick.core.roles.domain.exception.TntRoleException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** IDF-017: the aspect refuses on Mono and on Flux alike, never runs the method after a refusal, rejects plain returns. */
@SuppressWarnings("unchecked")
class TntPermissionAspectTest {

    static class Target {
        @RequirePermission(resource = "mission", action = "create")
        Mono<String> one() { return Mono.just("done"); }

        @RequirePermission(resource = "mission", action = "read")
        Flux<String> many() { return Flux.just("a", "b"); }

        @RequirePermission(resource = "mission", action = "read")
        String plain() { return "x"; }
    }

    private final TntPermissionEvaluator evaluator = mock(TntPermissionEvaluator.class);
    private final TntPermissionAspect aspect = new TntPermissionAspect(evaluator);
    private final AtomicInteger proceeded = new AtomicInteger();

    private ProceedingJoinPoint join(String methodName, Object result) throws Throwable {
        Method method = Target.class.getDeclaredMethod(methodName);
        ProceedingJoinPoint jp = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        when(signature.getMethod()).thenReturn(method);
        when(signature.toShortString()).thenReturn("Target." + methodName + "()");
        when(jp.getSignature()).thenReturn(signature);
        when(jp.proceed()).thenAnswer(inv -> {
            proceeded.incrementAndGet();
            return result;
        });
        return jp;
    }

    @Test
    void monoRunsWhenAllowedAndIsRefusedWhenNot() throws Throwable {
        when(evaluator.assertCanFromCurrentContext("mission", "create")).thenReturn(Mono.empty());
        StepVerifier.create((Mono<Object>) aspect.enforceMethodPermission(join("one", Mono.just("done"))))
                .expectNext("done").verifyComplete();

        proceeded.set(0);
        when(evaluator.assertCanFromCurrentContext("mission", "create"))
                .thenReturn(Mono.error(TntRoleException.forbidden("mission", "create")));
        StepVerifier.create((Mono<Object>) aspect.enforceMethodPermission(join("one", Mono.just("done"))))
                .expectError(TntRoleException.class).verify();
        assertThat(proceeded.get()).isZero();
    }

    @Test
    void fluxIsCheckedToo() throws Throwable {
        when(evaluator.assertCanFromCurrentContext("mission", "read")).thenReturn(Mono.empty());
        StepVerifier.create((Flux<Object>) aspect.enforceMethodPermission(join("many", Flux.just("a", "b"))))
                .expectNext("a", "b").verifyComplete();

        proceeded.set(0);
        when(evaluator.assertCanFromCurrentContext("mission", "read"))
                .thenReturn(Mono.error(TntRoleException.forbidden("mission", "read")));
        StepVerifier.create((Flux<Object>) aspect.enforceMethodPermission(join("many", Flux.just("a", "b"))))
                .expectError(TntRoleException.class).verify();
        assertThat(proceeded.get()).isZero();
    }

    @Test
    void aNonReactiveReturnFailsFast() throws Throwable {
        ProceedingJoinPoint jp = join("plain", "x");
        assertThatThrownBy(() -> aspect.enforceMethodPermission(jp)).isInstanceOf(UnsupportedOperationException.class);
    }
}
