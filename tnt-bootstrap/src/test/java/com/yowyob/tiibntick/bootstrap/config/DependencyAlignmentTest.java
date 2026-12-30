package com.yowyob.tiibntick.bootstrap.config;

import org.junit.jupiter.api.Test;

import java.net.URL;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * BOOT-009: the libraries of one family come in one version (the one of the Spring Boot BOM). The assembled
 * application used to mix Micrometer 1.13 with 1.16, Jackson 2.17 with 2.21 and Spring 7.0.8 with 7.0.7: combinations
 * nobody supports, that fail with a NoSuchMethodError at the first update of the BOM. The check reads the version in
 * the name of the jar each class is loaded from.
 */
class DependencyAlignmentTest {

    private static final Pattern JAR_VERSION = Pattern.compile("([^/\\\\]+)-(\\d[^/\\\\]*?)\\.jar");

    private static String version(String className) throws Exception {
        URL location = Class.forName(className).getProtectionDomain().getCodeSource().getLocation();
        Matcher m = JAR_VERSION.matcher(location.getPath().replace("!/", "/"));
        String found = null;
        while (m.find()) {
            found = m.group(2);
        }
        assertThat(found).as("version of the jar of %s (%s)", className, location).isNotNull();
        return found;
    }

    @Test
    void micrometerComesInOneVersion() throws Exception {
        String core = version("io.micrometer.core.instrument.MeterRegistry");
        assertThat(version("io.micrometer.observation.ObservationRegistry")).isEqualTo(core);
        assertThat(version("io.micrometer.common.KeyValue")).isEqualTo(core);
        assertThat(version("io.micrometer.prometheusmetrics.PrometheusMeterRegistry")).isEqualTo(core);
    }

    @Test
    void jackson2ComesInOneVersion() throws Exception {
        String databind = version("com.fasterxml.jackson.databind.ObjectMapper");
        assertThat(version("com.fasterxml.jackson.core.JsonParser")).isEqualTo(databind);
        assertThat(version("com.fasterxml.jackson.datatype.jsr310.JavaTimeModule")).isEqualTo(databind);
        // jackson-annotations is released as 2.x without the patch number
        assertThat(version("com.fasterxml.jackson.annotation.JsonProperty"))
                .isEqualTo(databind.substring(0, databind.lastIndexOf('.') > 0 && databind.chars()
                        .filter(c -> c == '.').count() > 1 ? databind.lastIndexOf('.') : databind.length()));
    }

    @Test
    void springFrameworkComesInOneVersion() throws Exception {
        String core = version("org.springframework.core.SpringVersion");
        Map.of("aop", "org.springframework.aop.framework.ProxyFactory",
                        "beans", "org.springframework.beans.factory.BeanFactory",
                        "context", "org.springframework.context.ApplicationContext",
                        "web", "org.springframework.web.server.ServerWebExchange",
                        "tx", "org.springframework.transaction.annotation.Transactional")
                .forEach((module, type) -> {
                    try {
                        assertThat(version(type)).as("spring-%s", module).isEqualTo(core);
                    } catch (Exception e) {
                        throw new AssertionError(e);
                    }
                });
    }

    @Test
    void tracingComesInOneVersion() throws Exception {
        assertThat(version("io.micrometer.tracing.Tracer"))
                .isEqualTo(version("io.micrometer.tracing.otel.bridge.OtelTracer"));
    }
}
