package com.yowyob.tiibntick.bootstrap.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pins the maintainer decision of 2026-12-07: Swagger UI and {@code /v3/api-docs} are served in
 * production, without authentication, at {@code https://tiibntick-core.yowyob.com}. It reverses
 * the closure of 2026-11-27 (Audit n°7 · #10); closing them again means changing this test too.
 *
 * <p>Deliberately does not boot the full {@code TiiBnTickApplication} (which needs live
 * Postgres/Redis/Kafka — unavailable in this sandbox, see {@code TiiBnTickApplicationIntegrationTest}
 * / {@code PublicPathsSecurityIntegrationTest} failures for the same reason) nor pulls in
 * springdoc's own auto-configuration (a well-tested third-party library — not what this
 * change needs to re-verify). Instead it loads the real
 * {@code tnt-bootstrap/src/main/resources/application.yml} from the classpath with the
 * {@code prod} profile active via a bare {@link SpringApplicationBuilder} (no
 * auto-configuration, {@link WebApplicationType#NONE}) and reads back the resolved
 * {@code Environment} properties — proving the YAML profile-override itself is correct,
 * which is the actual thing this change touches.
 *
 * @author MANFOUO Braun
 */
class SpringdocProdExposureTest {

    @Configuration
    static class EmptyConfig {
    }

    @Test
    void swaggerUiAndApiDocsAreEnabledInProd() {
        try (ConfigurableApplicationContext context = run("prod")) {
            assertDocumentationEnabled(context);
            assertThat(context.getEnvironment().getProperty("tnt.swagger.server-url"))
                    .as("\"Try it out\" must target the served domain")
                    .isEqualTo("https://tiibntick-core.yowyob.com");
        }
    }

    @Test
    void swaggerUiAndApiDocsAreEnabledWithoutProfile() {
        try (ConfigurableApplicationContext context = run()) {
            assertDocumentationEnabled(context);
        }
    }

    private static ConfigurableApplicationContext run(String... profiles) {
        return new SpringApplicationBuilder(EmptyConfig.class)
                .web(WebApplicationType.NONE)
                .profiles(profiles)
                .run();
    }

    private static void assertDocumentationEnabled(ConfigurableApplicationContext context) {
        assertThat(context.getEnvironment().getProperty("springdoc.swagger-ui.enabled", Boolean.class)).isTrue();
        assertThat(context.getEnvironment().getProperty("springdoc.api-docs.enabled", Boolean.class)).isTrue();
    }
}
