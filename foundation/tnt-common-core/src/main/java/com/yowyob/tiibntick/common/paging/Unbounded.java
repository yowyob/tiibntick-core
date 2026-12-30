package com.yowyob.tiibntick.common.paging;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a list route that must not go through the global window of {@link BoundedListAspect}: a small fixed catalogue
 * (the list is bounded by the code, not by the data) or a route that already paginates in its own way. A route that
 * declares a {@code limit}, {@code size}, {@code page} or {@code offset} request parameter is left alone without it.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface Unbounded {

    /** Why the route cannot grow. */
    String value();
}
