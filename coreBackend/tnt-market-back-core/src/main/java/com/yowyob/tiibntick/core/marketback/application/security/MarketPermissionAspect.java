package com.yowyob.tiibntick.core.marketback.application.security;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Applies {@link MarketPermission} to the Market use cases (reactive methods only).
 *
 * <p>Outermost on purpose: the check (and the role enrollment it may trigger, which writes to the main database) must
 * run before the Market transaction of a {@code @Transactional} use case opens, not inside it.</p>
 */
@Aspect
@Component
@org.springframework.core.annotation.Order(org.springframework.core.Ordered.HIGHEST_PRECEDENCE)
public class MarketPermissionAspect {

    private final MarketAccess access;

    public MarketPermissionAspect(MarketAccess access) {
        this.access = access;
    }

    /**
     * The annotation is read from the method, not bound as an advice argument: a bound argument makes the pointcut
     * dynamic, and with a reactive {@code @Transactional} (which proceeds later, on another thread) Spring could no
     * longer bind it ("Required to bind 2 arguments, but only bound 1") — every method carrying both failed.
     */
    @Around("@annotation(com.yowyob.tiibntick.core.marketback.application.security.MarketPermission)")
    public Object enforce(ProceedingJoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        MarketPermission permission = permissionOf(signature, joinPoint.getTarget());
        Class<?> returnType = signature.getReturnType();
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

    private static MarketPermission permissionOf(MethodSignature signature, Object target) {
        java.lang.reflect.Method method = signature.getMethod();
        MarketPermission found = org.springframework.core.annotation.AnnotationUtils.findAnnotation(method, MarketPermission.class);
        if (found == null && target != null) {
            java.lang.reflect.Method specific = org.springframework.aop.support.AopUtils.getMostSpecificMethod(method, target.getClass());
            found = org.springframework.core.annotation.AnnotationUtils.findAnnotation(specific, MarketPermission.class);
        }
        if (found == null) {
            throw new IllegalStateException("@MarketPermission not found on " + signature.toShortString());
        }
        return found;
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
