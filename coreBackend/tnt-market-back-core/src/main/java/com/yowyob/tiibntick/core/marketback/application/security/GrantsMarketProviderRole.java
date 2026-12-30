package com.yowyob.tiibntick.core.marketback.application.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The use case makes its caller a Market provider once it has succeeded (best effort, D-231: the first listing of a
 * person). The role is granted by {@link MarketProviderRoleAspect}, after the use case's own transaction is over: the
 * grant writes to the main database, whose connection cannot be opened from inside a Market transaction. Only methods
 * returning {@code Mono}.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface GrantsMarketProviderRole {
}
