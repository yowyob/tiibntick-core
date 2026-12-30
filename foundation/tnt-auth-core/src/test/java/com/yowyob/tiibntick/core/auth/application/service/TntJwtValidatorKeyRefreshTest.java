package com.yowyob.tiibntick.core.auth.application.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/** Audit 2026-12-25, REA-006: the Kernel key is loaded late and reloaded after a rotation, without a restart. */
@DisplayName("REA-006 — rechargement de la clé publique du Kernel")
class TntJwtValidatorKeyRefreshTest {

    private static KeyPair newPair() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(2048);
        return g.generateKeyPair();
    }

    private static String jwks(KeyPair pair) {
        RSAPublicKey k = (RSAPublicKey) pair.getPublic();
        Base64.Encoder enc = Base64.getUrlEncoder().withoutPadding();
        return "{\"keys\":[{\"kty\":\"RSA\",\"kid\":\"k\",\"n\":\"" + enc.encodeToString(k.getModulus().toByteArray().length > 256
                ? java.util.Arrays.copyOfRange(k.getModulus().toByteArray(), 1, k.getModulus().toByteArray().length)
                : k.getModulus().toByteArray()) + "\",\"e\":\"" + enc.encodeToString(k.getPublicExponent().toByteArray()) + "\"}]}";
    }

    private static String token(KeyPair pair) {
        return Jwts.builder().subject(UUID.randomUUID().toString())
                .expiration(new Date(System.currentTimeMillis() + 60_000)).signWith(pair.getPrivate()).compact();
    }

    private KernelPublicKeyProvider provider(AtomicReference<String> served) {
        WebClient client = WebClient.builder().exchangeFunction(req -> Mono.just(
                ClientResponse.create(HttpStatus.OK).header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                        .body(served.get()).build())).build();
        KernelPublicKeyProvider p = new KernelPublicKeyProvider(client, new ObjectMapper());
        ReflectionTestUtils.setField(p, "jwksPath", "/jwks");
        ReflectionTestUtils.setField(p, "expectedKeyId", "");
        return p;
    }

    private static void allowRefreshNow(KernelPublicKeyProvider p) {
        ((java.util.concurrent.atomic.AtomicLong) ReflectionTestUtils.getField(p, "lastAttemptNanos"))
                .set(System.nanoTime() - KernelPublicKeyProvider.MIN_REFRESH_INTERVAL.toNanos() - 1);
    }

    @Test
    @DisplayName("a Kernel that was down at startup is picked up on the first request that finds it up")
    void keyLoadedLate() throws Exception {
        KeyPair kernel = newPair();
        AtomicReference<String> served = new AtomicReference<>(jwks(kernel));
        KernelPublicKeyProvider p = provider(served);          // init() never ran: no key
        TntJwtValidator validator = new TntJwtValidator(p);
        StepVerifier.create(validator.validateAndExtract(token(kernel))).expectNextCount(1).verifyComplete();
    }

    @Test
    @DisplayName("after a key rotation the first token signed with the new key is accepted, a forged one is not")
    void keyRotated() throws Exception {
        KeyPair oldKey = newPair(), newKey = newPair(), attacker = newPair();
        AtomicReference<String> served = new AtomicReference<>(jwks(oldKey));
        KernelPublicKeyProvider p = provider(served);
        TntJwtValidator validator = new TntJwtValidator(p);
        StepVerifier.create(validator.validateAndExtract(token(oldKey))).expectNextCount(1).verifyComplete();

        served.set(jwks(newKey));                                // the Kernel rotates
        allowRefreshNow(p);
        StepVerifier.create(validator.validateAndExtract(token(newKey))).expectNextCount(1).verifyComplete();

        allowRefreshNow(p);
        StepVerifier.create(validator.validateAndExtract(token(attacker))).expectError().verify();
    }

    @Test
    @DisplayName("reloads are rate-limited: a flood of forged tokens triggers one fetch, not one per request")
    void reloadsAreRateLimited() throws Exception {
        KeyPair kernel = newPair(), attacker = newPair();
        java.util.concurrent.atomic.AtomicInteger fetches = new java.util.concurrent.atomic.AtomicInteger();
        WebClient client = WebClient.builder().exchangeFunction(req -> {
            fetches.incrementAndGet();
            return Mono.just(ClientResponse.create(HttpStatus.OK).header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                    .body(jwks(kernel)).build());
        }).build();
        KernelPublicKeyProvider p = new KernelPublicKeyProvider(client, new ObjectMapper());
        ReflectionTestUtils.setField(p, "jwksPath", "/jwks");
        ReflectionTestUtils.setField(p, "expectedKeyId", "");
        TntJwtValidator validator = new TntJwtValidator(p);
        for (int i = 0; i < 20; i++) {
            StepVerifier.create(validator.validateAndExtract(token(attacker))).expectError().verify();
        }
        org.assertj.core.api.Assertions.assertThat(fetches.get()).isLessThanOrEqualTo(1);
    }

    @Test
    @DisplayName("IDF-016: the claims tid / actor / oid / aid of the Kernel token are read (and the old long names still are)")
    void kernelClaimNamesAreRead() throws Exception {
        KeyPair kernel = newPair();
        KernelPublicKeyProvider p = provider(new AtomicReference<>(jwks(kernel)));
        TntJwtValidator validator = new TntJwtValidator(p);
        UUID tid = UUID.randomUUID(), actor = UUID.randomUUID(), oid = UUID.randomUUID(), aid = UUID.randomUUID();
        String kernelToken = Jwts.builder().subject(UUID.randomUUID().toString())
                .claim("tid", tid.toString()).claim("actor", actor.toString())
                .claim("oid", oid.toString()).claim("aid", aid.toString())
                .expiration(new Date(System.currentTimeMillis() + 60_000)).signWith(kernel.getPrivate()).compact();
        StepVerifier.create(validator.validateAndExtract(kernelToken)).assertNext(c -> {
            org.assertj.core.api.Assertions.assertThat(c.tenantId()).isEqualTo(tid);
            org.assertj.core.api.Assertions.assertThat(c.actorId()).isEqualTo(actor);
            org.assertj.core.api.Assertions.assertThat(c.organizationId()).isEqualTo(oid);
            org.assertj.core.api.Assertions.assertThat(c.agencyId()).isEqualTo(aid);
        }).verifyComplete();

        String legacy = Jwts.builder().subject(UUID.randomUUID().toString())
                .claim("tenant_id", tid.toString()).claim("agency_id", aid.toString())
                .expiration(new Date(System.currentTimeMillis() + 60_000)).signWith(kernel.getPrivate()).compact();
        StepVerifier.create(validator.validateAndExtract(legacy)).assertNext(c -> {
            org.assertj.core.api.Assertions.assertThat(c.tenantId()).isEqualTo(tid);
            org.assertj.core.api.Assertions.assertThat(c.agencyId()).isEqualTo(aid);
        }).verifyComplete();
    }
}
