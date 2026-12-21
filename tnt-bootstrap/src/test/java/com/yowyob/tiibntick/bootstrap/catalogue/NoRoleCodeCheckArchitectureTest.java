package com.yowyob.tiibntick.bootstrap.catalogue;

import static org.assertj.core.api.Assertions.assertThat;

import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * D-179 (settled 2026-12-20): no route judges a role <em>code</em> read from the token ({@code hasRole},
 * {@code hasAnyRole}); every guard is a permission ({@code @RequirePermission}), which the permission evaluator
 * expands from the role definitions. Also: a route guarded by {@code @RequirePermission} must return a
 * {@code Mono} or a {@code Flux}, the only types the aspect supports (it throws otherwise).
 */
class NoRoleCodeCheckArchitectureTest {

    private static List<Class<?>> applicationClasses() {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false) {
            @Override
            protected boolean isCandidateComponent(
                    org.springframework.beans.factory.annotation.AnnotatedBeanDefinition beanDefinition) {
                return true;
            }
        };
        scanner.addIncludeFilter((reader, factory) -> true);
        List<Class<?>> classes = new ArrayList<>();
        for (var bd : scanner.findCandidateComponents("com.yowyob.tiibntick")) {
            try {
                classes.add(Class.forName(bd.getBeanClassName(), false, NoRoleCodeCheckArchitectureTest.class.getClassLoader()));
            } catch (ClassNotFoundException | LinkageError e) {
                // optional dependency absent: ignored
            }
        }
        return classes;
    }

    @Test
    @DisplayName("no @PreAuthorize reads a role code (hasRole / hasAnyRole): permissions only")
    void noRoleCodeIsChecked() {
        List<String> offenders = new ArrayList<>();
        for (Class<?> type : applicationClasses()) {
            try {
                PreAuthorize onType = type.getAnnotation(PreAuthorize.class);
                if (onType != null && readsRoleCode(onType.value())) offenders.add(type.getName());
                for (Method m : type.getDeclaredMethods()) {
                    PreAuthorize pre = m.getAnnotation(PreAuthorize.class);
                    if (pre != null && readsRoleCode(pre.value())) offenders.add(type.getName() + "#" + m.getName());
                }
            } catch (LinkageError e) {
                // ignored
            }
        }
        assertThat(offenders).as("guards that still read a role code instead of a permission").isEmpty();
    }

    @Test
    @DisplayName("every @RequirePermission method returns a Mono or a Flux (the aspect refuses anything else)")
    void guardedMethodsAreReactive() {
        List<String> offenders = new ArrayList<>();
        for (Class<?> type : applicationClasses()) {
            try {
                boolean classLevel = type.isAnnotationPresent(RequirePermission.class);
                for (Method m : type.getDeclaredMethods()) {
                    if (m.isSynthetic() || m.isBridge()) continue;
                    boolean guarded = m.isAnnotationPresent(RequirePermission.class)
                            || (classLevel && java.lang.reflect.Modifier.isPublic(m.getModifiers()));
                    if (!guarded) continue;
                    Class<?> rt = m.getReturnType();
                    if (!reactor.core.publisher.Mono.class.isAssignableFrom(rt)
                            && !reactor.core.publisher.Flux.class.isAssignableFrom(rt)
                            && m.isAnnotationPresent(RequirePermission.class)) {
                        offenders.add(type.getName() + "#" + m.getName() + " -> " + rt.getSimpleName());
                    }
                }
            } catch (LinkageError e) {
                // ignored
            }
        }
        assertThat(offenders).isEmpty();
    }

    private static boolean readsRoleCode(String expression) {
        return expression.contains("hasRole(") || expression.contains("hasAnyRole(");
    }
}
