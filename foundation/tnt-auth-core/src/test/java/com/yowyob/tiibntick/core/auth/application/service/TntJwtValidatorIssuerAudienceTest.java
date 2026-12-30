package com.yowyob.tiibntick.core.auth.application.service;

import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.test.StepVerifier;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Date;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** SEC-012: the issuer and audience of the Kernel token are checked only when the configuration asks (delivered off). */
@DisplayName("SEC-012 — émetteur et audience du jeton, pilotés par configuration")
class TntJwtValidatorIssuerAudienceTest {

    private KeyPair kernel;
    private TntJwtValidator validator;

    @BeforeEach
    void setUp() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(2048);
        kernel = g.generateKeyPair();
        KernelPublicKeyProvider provider = mock(KernelPublicKeyProvider.class);
        when(provider.getPublicKey()).thenReturn(kernel.getPublic());
        when(provider.hasKey()).thenReturn(true);
        validator = new TntJwtValidator(provider);
    }

    private String token(String issuer, String audience) {
        var b = Jwts.builder().subject(UUID.randomUUID().toString())
                .expiration(new Date(System.currentTimeMillis() + 60_000));
        if (issuer != null) {
            b.issuer(issuer);
        }
        if (audience != null) {
            b.audience().add(audience);
        }
        return b.signWith(kernel.getPrivate()).compact();
    }

    private void enforce(String issuer, String audience) {
        ReflectionTestUtils.setField(validator, "enforceIssuerAudience", true);
        ReflectionTestUtils.setField(validator, "expectedIssuer", issuer);
        ReflectionTestUtils.setField(validator, "expectedAudience", audience);
    }

    @Test
    @DisplayName("delivered off: any issuer and audience pass, as before")
    void offByDefault() {
        StepVerifier.create(validator.validateAndExtract(token("somebody-else", "another-api")))
                .expectNextCount(1).verifyComplete();
        StepVerifier.create(validator.validateAndExtract(token(null, null))).expectNextCount(1).verifyComplete();
    }

    @Test
    @DisplayName("on: the issuer must be the expected one")
    void issuerEnforced() {
        enforce("kernel-core", "");
        StepVerifier.create(validator.validateAndExtract(token("kernel-core", null))).expectNextCount(1).verifyComplete();
        StepVerifier.create(validator.validateAndExtract(token("somebody-else", null))).expectError().verify();
        StepVerifier.create(validator.validateAndExtract(token(null, null))).expectError().verify();
    }

    @Test
    @DisplayName("on: the audience must contain the expected one, when one is configured")
    void audienceEnforced() {
        enforce("kernel-core", "tiibntick-core");
        StepVerifier.create(validator.validateAndExtract(token("kernel-core", "tiibntick-core")))
                .expectNextCount(1).verifyComplete();
        StepVerifier.create(validator.validateAndExtract(token("kernel-core", "another-api"))).expectError().verify();
        StepVerifier.create(validator.validateAndExtract(token("kernel-core", null))).expectError().verify();
    }
}
