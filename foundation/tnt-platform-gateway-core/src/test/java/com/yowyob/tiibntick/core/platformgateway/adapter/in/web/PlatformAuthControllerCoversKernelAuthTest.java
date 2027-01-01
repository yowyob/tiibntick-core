package com.yowyob.tiibntick.core.platformgateway.adapter.in.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;

import java.io.File;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Maintainer directive of 2026-12-13: the Core exposes absolutely every Kernel {@code /api/auth/*} operation, under
 * {@code /api/v1/auth/*}. The reference is {@code docs/kernel-api/openapi.json} (refreshed by
 * {@code scripts/fetch-kernel-openapi.sh}): when the Kernel adds an auth operation and the doc is refreshed, this test
 * fails until the matching route is added to {@link PlatformAuthController}.
 */
class PlatformAuthControllerCoversKernelAuthTest {

    private static final String PREFIX = "/api/auth";
    private static final String CORE_PREFIX = "/api/v1/auth";

    @Test
    void everyKernelAuthOperationHasItsRouteInTheCore() throws Exception {
        Set<String> kernel = kernelAuthOperations();
        Set<String> core = coreAuthOperations();

        assertThat(kernel).as("operations read from docs/kernel-api/openapi.json").hasSizeGreaterThan(30);
        Set<String> missing = new TreeSet<>(kernel);
        missing.removeAll(core);
        assertThat(missing)
                .as("Kernel /api/auth operations with no /api/v1/auth route in PlatformAuthController")
                .isEmpty();
    }

    private static Set<String> kernelAuthOperations() throws Exception {
        File spec = new File("../../docs/kernel-api/openapi.json");
        JsonNode paths = new ObjectMapper().readTree(spec).get("paths");
        Set<String> ops = new TreeSet<>();
        for (Iterator<Map.Entry<String, JsonNode>> it = paths.fields(); it.hasNext(); ) {
            var path = it.next();
            if (!path.getKey().startsWith(PREFIX + "/")) {
                continue;
            }
            for (Iterator<String> methods = path.getValue().fieldNames(); methods.hasNext(); ) {
                String method = methods.next();
                if (Set.of("get", "post", "put", "patch", "delete").contains(method)) {
                    ops.add(method.toUpperCase() + " " + normalise(path.getKey().substring(PREFIX.length())));
                }
            }
        }
        return ops;
    }

    private static Set<String> coreAuthOperations() {
        Set<String> ops = new TreeSet<>();
        for (Method m : PlatformAuthController.class.getDeclaredMethods()) {
            add(ops, "POST", m.getAnnotation(PostMapping.class) == null ? null : m.getAnnotation(PostMapping.class).value());
            add(ops, "GET", m.getAnnotation(GetMapping.class) == null ? null : m.getAnnotation(GetMapping.class).value());
            add(ops, "DELETE", m.getAnnotation(DeleteMapping.class) == null ? null : m.getAnnotation(DeleteMapping.class).value());
            add(ops, "PUT", m.getAnnotation(PutMapping.class) == null ? null : m.getAnnotation(PutMapping.class).value());
            add(ops, "PATCH", m.getAnnotation(PatchMapping.class) == null ? null : m.getAnnotation(PatchMapping.class).value());
        }
        return ops;
    }

    private static void add(Set<String> ops, String method, String[] values) {
        if (values != null) {
            Arrays.stream(values).forEach(v -> ops.add(method + " " + normalise(v)));
        }
    }

    /** {@code /me/spaces/{tenantId}} and {@code /me/spaces/{id}} are the same route. */
    private static String normalise(String path) {
        return path.replaceAll("\\{[^/}]+}", "{}");
    }
}
