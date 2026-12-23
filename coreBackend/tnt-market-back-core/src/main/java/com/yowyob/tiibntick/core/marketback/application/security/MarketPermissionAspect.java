package com.yowyob.tiibntick.core.marketback.application.security;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Applies {@link MarketPermission} to the Market use cases (reactive methods only). */
@Aspect
@Component
public class MarketPermissionAspect {

    private final MarketAccess access;

    public MarketPermissionAspect(MarketAccess access) {
        this.access = access;
    }

    @Around("@annotation(permission)")
    public Object enforce(ProceedingJoinPoint joinPoint, MarketPermission permission) {
        Class<?> returnType = ((MethodSignature) joinPoint.getSignature()).getReturnType();
        Mono<Void> check = access.requireMarketPermission(permission.resource(), permission.action());
        if (Mono.class.isAssignableFrom(returnType)) {
            return check.then(Mono.defer(() -> proceedMono(joinPoint)));
        }
        if (Flux.class.isAssignableFrom(returnType)) {
            return check.thenMany(Flux.defer(() -> proceedFlux(joinPoint)));
        }
        throw new UnsupportedOperationException("@MarketPermission needs a Mono or Flux method: "
                + joinPoint.getSignature().toShortString());
    }

    private static Mono<?> proceedMono(ProceedingJoinPoint jp) {
        try {
            return (Mono<?>) jp.proceed();
        } catch (Throwable t) {
            return Mono.error(t);
        }
    }

    private static Flux<?> proceedFlux(ProceedingJoinPoint jp) {
        try {
            return (Flux<?>) jp.proceed();
        } catch (Throwable t) {
            return Flux.error(t);
        }
    }
}
