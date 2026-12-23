package com.yowyob.tiibntick.core.marketback.application.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The permission an end user needs to run a Market use case (decision D-231). Unlike {@code @RequirePermission}, it is
 * evaluated by {@link MarketAccess}, which knows that most Market calls come from the Market backend with no end user
 * attached yet; see the modes there. Only methods returning {@code Mono} or {@code Flux}.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface MarketPermission {
    String resource();
    String action();
}
