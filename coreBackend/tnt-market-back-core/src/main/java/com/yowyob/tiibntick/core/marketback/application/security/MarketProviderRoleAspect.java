package com.yowyob.tiibntick.core.marketback.application.security;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Applies {@link GrantsMarketProviderRole}. Outermost on purpose (like {@link MarketPermissionAspect}): the grant runs
 * after the Market transaction of the use case has committed, never inside it.
 */
@Aspect
@Component
@org.springframework.core.annotation.Order(org.springframework.core.Ordered.HIGHEST_PRECEDENCE)
public class MarketProviderRoleAspect {

    private final MarketProviderRoleGrants grants;

    public MarketProviderRoleAspect(MarketProviderRoleGrants grants) {
        this.grants = grants;
    }

    @Around("@annotation(com.yowyob.tiibntick.core.marketback.application.security.GrantsMarketProviderRole)")
    public Object grantAfter(ProceedingJoinPoint joinPoint) {
        Mono<?> run = Mono.defer(() -> {
            try {
                return (Mono<?>) joinPoint.proceed();
            } catch (Throwable t) {
                return Mono.error(t);
            }
        });
        // the tenant is the caller's own (null: taken from the security context)
        return run.flatMap(result -> grants.grantToCurrentUser(null).thenReturn(result));
    }
}
