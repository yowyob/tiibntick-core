package com.yowyob.tiibntick.bootstrap.config;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import com.yowyob.tiibntick.core.organization.config.OrganizationCoreAutoConfiguration;
import com.yowyob.tiibntick.core.tp.config.TntTpCoreAutoConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.PropertyResolver;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.PropertySourcesPropertyResolver;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * {@code TNT_KERNEL_BASE_URL} is the single address of the Kernel: the Core's calls, the signing
 * keys used to verify login tokens and the fallbacks of the module clients all follow it.
 *
 * <p>Reads the real {@code src/main/resources/application.yml} as a file: on the test classpath,
 * {@code config/application.yml} overrides these very keys to keep tests off the real Kernel.
 */
class KernelAddressAlignmentTest {

    private static final String JWKS_KEY = "spring.security.oauth2.resourceserver.jwt.jwk-set-uri";
    private static final String PUBLIC_KERNEL = "https://kernel-core.yowyob.com/kernel-api";
    private static final String OTHER_KERNEL = "http://kernel.internal.test:8080";

    @Test
    void tokenKeysFollowTheKernelAddressWithAndWithoutProdProfile() throws IOException {
        Map<String, Object> env = Map.of("TNT_KERNEL_BASE_URL", OTHER_KERNEL);

        for (boolean prod : List.of(false, true)) {
            assertThat(resolver(env, prod).getProperty(JWKS_KEY))
                    .as("prod profile: %s", prod)
                    .isEqualTo(OTHER_KERNEL + "/.well-known/jwks.json");
        }
    }

    @Test
    void publicKernelRemainsTheDefaultAndJwksUriRemainsAnOverride() throws IOException {
        assertThat(resolver(Map.of(), true).getProperty(JWKS_KEY))
                .isEqualTo(PUBLIC_KERNEL + "/.well-known/jwks.json");

        Map<String, Object> env = Map.of("TNT_KERNEL_BASE_URL", OTHER_KERNEL,
                "JWT_JWK_SET_URI", "http://keys.test/jwks.json");
        assertThat(resolver(env, true).getProperty(JWKS_KEY)).isEqualTo("http://keys.test/jwks.json");
    }

    @Test
    void moduleClientsFallBackToTheKernelAddress() throws Exception {
        PropertyResolver resolver = resolver(Map.of("TNT_KERNEL_BASE_URL", OTHER_KERNEL), false);

        assertThat(resolver.resolveRequiredPlaceholders(
                valueOf(OrganizationCoreAutoConfiguration.class, "kernelOrganizationBaseUrl")))
                .isEqualTo(OTHER_KERNEL);
        assertThat(resolver.resolveRequiredPlaceholders(
                valueOf(TntTpCoreAutoConfiguration.class, "kernelTpBaseUrl")))
                .isEqualTo(OTHER_KERNEL);
    }

    @Test
    void aTokenSignedByTheConfiguredKernelIsAcceptedAndAnotherKernelsTokenIsRejected() throws Exception {
        RSAKey configured = new RSAKeyGenerator(2048).keyID("kernel-core-key-1").generate();
        // Same key id, different key: what the dev and production Kernels look like.
        RSAKey foreign = new RSAKeyGenerator(2048).keyID("kernel-core-key-1").generate();
        byte[] jwks = new JWKSet(configured.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);

        HttpServer kernel = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        kernel.createContext("/kernel-api/.well-known/jwks.json", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, jwks.length);
            exchange.getResponseBody().write(jwks);
            exchange.close();
        });
        kernel.start();
        try {
            String baseUrl = "http://127.0.0.1:" + kernel.getAddress().getPort() + "/kernel-api";
            ReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder
                    .withJwkSetUri(resolver(Map.of("TNT_KERNEL_BASE_URL", baseUrl), true).getProperty(JWKS_KEY))
                    .build();

            assertThat(decoder.decode(token(configured)).block().getSubject()).isEqualTo("user-1");
            assertThatThrownBy(() -> decoder.decode(token(foreign)).block()).isInstanceOf(JwtException.class);
        } finally {
            kernel.stop(0);
        }
    }

    private static String token(RSAKey key) throws Exception {
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(),
                new JWTClaimsSet.Builder().subject("user-1")
                        .expirationTime(Date.from(Instant.now().plusSeconds(60))).build());
        jwt.sign(new RSASSASigner(key));
        return jwt.serialize();
    }

    private static String valueOf(Class<?> type, String field) throws NoSuchFieldException {
        return type.getDeclaredField(field).getAnnotation(Value.class).value();
    }

    /** The given environment variables over the main application.yml, and nothing else. */
    private static PropertyResolver resolver(Map<String, Object> env, boolean prod) throws IOException {
        List<PropertySource<?>> documents = new YamlPropertySourceLoader()
                .load("main", new FileSystemResource("src/main/resources/application.yml"));
        MutablePropertySources sources = new MutablePropertySources();
        sources.addLast(new SystemEnvironmentPropertySource("env", env));
        if (prod) {
            sources.addLast(documents.stream()
                    .filter(d -> "prod".equals(d.getProperty("spring.config.activate.on-profile")))
                    .findFirst().orElseThrow());
        }
        sources.addLast(documents.get(0));
        return new PropertySourcesPropertyResolver(sources);
    }
}
