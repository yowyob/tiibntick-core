package com.yowyob.tiibntick.bootstrap.config;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

/** BOOT-031: one single SolutionContext bean is declared by the configuration classes of the application. */
class SolutionContextSingleBeanTest {

    @Test
    void onlyOneBeanMethodProducesTheSolutionContext() {
        long producers = Arrays.stream(new Class<?>[] {TntCoreConfig.class, ApplicationProfileConfig.class})
                .flatMap(c -> Arrays.stream(c.getDeclaredMethods()))
                .filter(m -> m.isAnnotationPresent(org.springframework.context.annotation.Bean.class))
                .map(Method::getReturnType)
                .filter(SolutionContext.class::equals)
                .count();
        assertThat(producers).isEqualTo(1);
    }
}
