package com.yowyob.tiibntick.core.actor.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository;
import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import com.yowyob.tiibntick.core.auth.application.port.out.IIdentityRequirementPolicy;
import com.yowyob.tiibntick.core.auth.application.port.out.ITermsPolicy;
import com.yowyob.tiibntick.core.auth.domain.exception.TermsRequiredException;
import com.yowyob.tiibntick.core.auth.domain.exception.IdentityRequiredException;
import com.yowyob.tiibntick.core.auth.domain.model.AccountStatus;
import com.yowyob.tiibntick.core.auth.domain.model.IdentityRules;
import com.yowyob.tiibntick.core.auth.domain.model.IdentityScope;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class AccountEligibilityServiceTest {

    private final UUID user = UUID.randomUUID(), tenant = UUID.randomUUID();
    private final ITntUserRepository users = mock(ITntUserRepository.class);
    private final IIdentityRequirementPolicy policy = mock(IIdentityRequirementPolicy.class);

    private AccountEligibilityService service() {
        var beans = new StaticListableBeanFactory(Map.of("p", policy));
        return new AccountEligibilityService(users, beans.getBeanProvider(IIdentityRequirementPolicy.class));
    }

    private TntUser person(String kyc) {
        Instant now = Instant.now();
        return new TntUser(user, now, tenant, null, now, null, AccountStatus.ACTIVE, null, now, null, null, kyc, null, null,
                null, null, null, 0);
    }

    @Test
    void aRuleThatIsOffAsksNothing() {
        when(policy.rulesOf(tenant)).thenReturn(Mono.just(IdentityRules.defaults()));

        StepVerifier.create(service().requireIdentity(user, tenant, IdentityScope.DELIVERY)).verifyComplete();
    }

    @Test
    void whenTheRuleIsOnAnUnverifiedPersonIsRefusedWithTheCode() {
        when(policy.rulesOf(tenant)).thenReturn(Mono.just(new IdentityRules(true, null, true, true)));
        when(users.findById(user)).thenReturn(Mono.just(person("UNDER_REVIEW")));

        StepVerifier.create(service().requireIdentity(user, tenant, IdentityScope.DELIVERY))
                .expectErrorSatisfies(e -> {
                    assertThat(e).isInstanceOf(IdentityRequiredException.class);
                    assertThat(((IdentityRequiredException) e).getStatusCode().value()).isEqualTo(403);
                    assertThat(((IdentityRequiredException) e).getBody().getProperties()).containsEntry("code", "IDENTITY_REQUIRED");
                }).verify();
    }

    @Test
    void aVerifiedPersonPassesEveryScope() {
        when(policy.rulesOf(tenant)).thenReturn(Mono.just(new IdentityRules(true, null, true, true)));
        when(users.findById(user)).thenReturn(Mono.just(person("VERIFIED")));

        for (IdentityScope scope : IdentityScope.values()) {
            StepVerifier.create(service().requireIdentity(user, tenant, scope)).verifyComplete();
        }
    }

    @Test
    void aRuleStartingLaterDoesNotStopAnyoneBeforeItsDate() {
        when(policy.rulesOf(tenant)).thenReturn(Mono.just(new IdentityRules(true, Instant.now().plusSeconds(3600), true, true)));
        when(users.findById(user)).thenReturn(Mono.just(person("PENDING")));

        StepVerifier.create(service().requireIdentity(user, tenant, IdentityScope.DELIVERY)).verifyComplete();
        StepVerifier.create(service().requireIdentity(user, tenant, IdentityScope.WITHDRAWAL))
                .expectError(IdentityRequiredException.class).verify();
    }

    @Test
    void aPersonAbsentFromTheRegistryIsNotVerified() {
        when(policy.rulesOf(tenant)).thenReturn(Mono.just(new IdentityRules(false, null, true, true)));
        when(users.findById(user)).thenReturn(Mono.empty());

        StepVerifier.create(service().requireIdentity(user, tenant, IdentityScope.RELAY_OPS))
                .expectError(IdentityRequiredException.class).verify();
    }

    @Test
    void anUnreadableRegistryOrRulesStoreLetsThePersonThrough() {
        when(policy.rulesOf(tenant)).thenReturn(Mono.just(new IdentityRules(true, null, true, true)));
        when(users.findById(any())).thenReturn(Mono.error(new IllegalStateException("db down")));
        StepVerifier.create(service().requireIdentity(user, tenant, IdentityScope.WITHDRAWAL)).verifyComplete();

        when(policy.rulesOf(tenant)).thenReturn(Mono.error(new IllegalStateException("db down")));
        StepVerifier.create(service().requireIdentity(user, tenant, IdentityScope.WITHDRAWAL)).verifyComplete();
    }

    // ── D-377: terms of use ───────────────────────────────────────────────────

    private AccountEligibilityService withTerms(ITermsPolicy terms) {
        AccountEligibilityService service = service();
        service.setTermsPolicy(new StaticListableBeanFactory(Map.of("t", terms)).getBeanProvider(ITermsPolicy.class));
        return service;
    }

    private TntUser personWhoAccepted(String version) {
        Instant now = Instant.now();
        return new TntUser(user, now, tenant, null, now, null, AccountStatus.ACTIVE, null, now, null, null, "VERIFIED", null,
                null, null, version, version == null ? null : now, 0);
    }

    @Test
    void withoutAPublishedVersionNothingIsAskedAboutTheTerms() {
        ITermsPolicy terms = mock(ITermsPolicy.class);
        when(terms.currentVersion(tenant)).thenReturn(Mono.empty());

        StepVerifier.create(withTerms(terms).requireTerms(user, tenant)).verifyComplete();
        StepVerifier.create(service().requireTerms(user, tenant)).verifyComplete(); // no terms policy at all
    }

    @Test
    void aPersonWhoHasNotAcceptedTheCurrentVersionIsRefusedWithTheVersionToAccept() {
        ITermsPolicy terms = mock(ITermsPolicy.class);
        when(terms.currentVersion(tenant)).thenReturn(Mono.just("2027-01"));
        when(users.findById(user)).thenReturn(Mono.just(personWhoAccepted("2026-12")));

        StepVerifier.create(withTerms(terms).requireTerms(user, tenant))
                .expectErrorSatisfies(e -> {
                    assertThat(e).isInstanceOf(TermsRequiredException.class);
                    assertThat(((TermsRequiredException) e).getBody().getProperties())
                            .containsEntry("code", "TERMS_REQUIRED").containsEntry("termsVersion", "2027-01");
                }).verify();
    }

    // ── D-368: a parcel declared above the administrator's threshold needs a verified identity ──────────────────────

    private AccountEligibilityService withThreshold(String threshold) {
        var rules = mock(com.yowyob.tiibntick.core.auth.application.port.out.IDeliveryOpsRulesPolicy.class);
        when(rules.deliveryOpsRulesOf(tenant)).thenReturn(Mono.just(
                new com.yowyob.tiibntick.core.auth.domain.model.DeliveryOpsRules(false, 10,
                        new java.math.BigDecimal("50000"), new java.math.BigDecimal(threshold), "XAF")));
        var service = service();
        service.setOpsRules(new StaticListableBeanFactory(Map.of("r", rules))
                .getBeanProvider(com.yowyob.tiibntick.core.auth.application.port.out.IDeliveryOpsRulesPolicy.class));
        return service;
    }

    @Test
    void aDeclaredValueAboveTheThresholdRefusesAnUnverifiedPersonWithScopeDeclaredValue() {
        when(users.findById(user)).thenReturn(Mono.just(person("PENDING")));
        StepVerifier.create(withThreshold("100000")
                        .requireIdentityForDeclaredValue(user, tenant, new java.math.BigDecimal("100001")))
                .expectErrorSatisfies(e -> {
                    assertThat(e).isInstanceOf(IdentityRequiredException.class);
                    assertThat(((IdentityRequiredException) e).scope()).isEqualTo(IdentityScope.DECLARED_VALUE);
                }).verify();
    }

    @Test
    void aPersonUpToDateOrAnUnreadableStorePasses_andTheIdentityCheckAsksTheTermsFirst() {
        ITermsPolicy terms = mock(ITermsPolicy.class);
        when(terms.currentVersion(tenant)).thenReturn(Mono.just("2027-01"));
        when(users.findById(user)).thenReturn(Mono.just(personWhoAccepted("2027-01")));
        when(policy.rulesOf(tenant)).thenReturn(Mono.just(IdentityRules.defaults()));
        StepVerifier.create(withTerms(terms).requireIdentity(user, tenant, IdentityScope.WITHDRAWAL)).verifyComplete();

        reset(terms);
        when(terms.currentVersion(tenant)).thenReturn(Mono.error(new IllegalStateException("db down")));
        StepVerifier.create(withTerms(terms).requireTerms(user, tenant)).verifyComplete();

        reset(terms, users);
        when(terms.currentVersion(tenant)).thenReturn(Mono.just("2027-01"));
        when(users.findById(user)).thenReturn(Mono.just(personWhoAccepted(null)));
        StepVerifier.create(withTerms(terms).requireIdentity(user, tenant, IdentityScope.DELIVERY))
                .expectError(TermsRequiredException.class).verify();
    }

    @Test
    void aDeclaredValueAtOrBelowTheThresholdAsksNothing() {
        StepVerifier.create(withThreshold("100000")
                .requireIdentityForDeclaredValue(user, tenant, new java.math.BigDecimal("100000"))).verifyComplete();
        StepVerifier.create(withThreshold("100000")
                .requireIdentityForDeclaredValue(user, tenant, new java.math.BigDecimal("5000"))).verifyComplete();
    }

    @Test
    void aVerifiedPersonMayDeclareAnyValue() {
        when(users.findById(user)).thenReturn(Mono.just(person("VERIFIED")));
        StepVerifier.create(withThreshold("100000")
                .requireIdentityForDeclaredValue(user, tenant, new java.math.BigDecimal("9000000"))).verifyComplete();
    }

    @Test
    void withoutTheRulesBeanNothingIsAsked() {
        StepVerifier.create(service().requireIdentityForDeclaredValue(user, tenant, new java.math.BigDecimal("9000000")))
                .verifyComplete();
    }
}
