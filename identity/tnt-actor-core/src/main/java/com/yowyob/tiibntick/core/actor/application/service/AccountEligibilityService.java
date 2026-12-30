package com.yowyob.tiibntick.core.actor.application.service;

import com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository;
import com.yowyob.tiibntick.core.auth.application.port.in.IAccountEligibility;
import com.yowyob.tiibntick.core.auth.application.port.out.IIdentityRequirementPolicy;
import com.yowyob.tiibntick.core.auth.domain.exception.IdentityRequiredException;
import com.yowyob.tiibntick.core.auth.domain.model.IdentityRules;
import com.yowyob.tiibntick.core.auth.domain.model.IdentityScope;
import java.time.Clock;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/** Decides, from the person's verified identity and the tenant's switches, whether an action may proceed (D-262). */
@Service
public class AccountEligibilityService implements IAccountEligibility {

    private static final Logger log = LoggerFactory.getLogger(AccountEligibilityService.class);

    private final ITntUserRepository users;
    private final ObjectProvider<IIdentityRequirementPolicy> policy;
    private final Clock clock;
    private ObjectProvider<com.yowyob.tiibntick.core.auth.application.port.out.IDeliveryOpsRulesPolicy> opsRules;

    /** D-368: the threshold of the declared value. Optional (setter): absent, nothing is asked for a declared value. */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setOpsRules(
            ObjectProvider<com.yowyob.tiibntick.core.auth.application.port.out.IDeliveryOpsRulesPolicy> opsRules) {
        this.opsRules = opsRules;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public AccountEligibilityService(ITntUserRepository users, ObjectProvider<IIdentityRequirementPolicy> policy) {
        this(users, policy, Clock.systemUTC());
    }

    public AccountEligibilityService(ITntUserRepository users, ObjectProvider<IIdentityRequirementPolicy> policy, Clock clock) {
        this.users = users;
        this.policy = policy;
        this.clock = clock;
    }

    private ObjectProvider<com.yowyob.tiibntick.core.auth.application.port.out.ITermsPolicy> terms;

    /** Optional: without a terms policy nothing is asked about the terms of use (module tests, administration absent). */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setTermsPolicy(ObjectProvider<com.yowyob.tiibntick.core.auth.application.port.out.ITermsPolicy> terms) {
        this.terms = terms;
    }

    @Override
    public Mono<Void> requireTerms(UUID userId, UUID tenantId) {
        var source = terms == null ? null : terms.getIfAvailable();
        if (source == null || tenantId == null) {
            return Mono.empty();
        }
        return source.currentVersion(tenantId)
                .flatMap(required -> users.findById(userId)
                        .map(u -> u.termsVersion() == null ? "" : u.termsVersion())
                        .defaultIfEmpty("")
                        .flatMap(accepted -> required.equals(accepted) ? Mono.<Void>empty()
                                : Mono.<Void>error(new com.yowyob.tiibntick.core.auth.domain.exception.TermsRequiredException(required))))
                .onErrorResume(e -> {
                    if (e instanceof com.yowyob.tiibntick.core.auth.domain.exception.TermsRequiredException) {
                        return Mono.error(e);
                    }
                    log.warn("Terms of use of {} could not be checked ({}); the person is let through", userId, e.toString());
                    return Mono.empty();
                });
    }

    @Override
    public Mono<Void> requireIdentity(UUID userId, UUID tenantId, IdentityScope scope) {
        return requireTerms(userId, tenantId).then(Mono.defer(() -> requireIdentityOnly(userId, tenantId, scope)));
    }

    private Mono<Void> requireIdentityOnly(UUID userId, UUID tenantId, IdentityScope scope) {
        IIdentityRequirementPolicy rulesSource = policy.getIfAvailable();
        Mono<IdentityRules> rules = rulesSource == null || tenantId == null ? Mono.just(IdentityRules.defaults())
                : rulesSource.rulesOf(tenantId).defaultIfEmpty(IdentityRules.defaults());
        return rules
                .flatMap(r -> !r.required(scope, clock.instant()) ? Mono.<Void>empty()
                        : users.findById(userId)
                                .map(u -> u.identityVerified())
                                .defaultIfEmpty(false)
                                .flatMap(verified -> verified ? Mono.<Void>empty()
                                        : Mono.<Void>error(new IdentityRequiredException(scope))))
                .onErrorResume(e -> {
                    if (e instanceof IdentityRequiredException) {
                        return Mono.error(e);
                    }
                    // Q3: a registry that cannot be read never locks everybody out.
                    log.warn("Identity rule for {} could not be checked ({}); the person is let through", userId, e.toString());
                    return Mono.empty();
                });
    }

    @Override
    public Mono<Void> requireVerifiedIdentity(UUID userId, IdentityScope scope) {
        return users.findById(userId)
                .map(u -> u.identityVerified())
                .defaultIfEmpty(false)
                .flatMap(verified -> verified ? Mono.<Void>empty()
                        : Mono.<Void>error(new IdentityRequiredException(scope)))
                .onErrorResume(e -> {
                    if (e instanceof IdentityRequiredException) {
                        return Mono.error(e);
                    }
                    log.warn("Identity of {} could not be checked ({}); the person is let through", userId, e.toString());
                    return Mono.empty();
                });
    }

    @Override
    public Mono<Void> requireIdentityForDeclaredValue(UUID userId, UUID tenantId, java.math.BigDecimal declaredValue) {
        var policy = opsRules == null ? null : opsRules.getIfAvailable();
        if (policy == null || declaredValue == null || tenantId == null) {
            return Mono.empty();
        }
        return policy.deliveryOpsRulesOf(tenantId)
                .defaultIfEmpty(com.yowyob.tiibntick.core.auth.domain.model.DeliveryOpsRules.defaults())
                .flatMap(r -> !r.needsIdentity(declaredValue) ? Mono.<Void>empty()
                        : users.findById(userId).map(u -> u.identityVerified()).defaultIfEmpty(false)
                                .flatMap(verified -> verified ? Mono.<Void>empty()
                                        : Mono.<Void>error(new IdentityRequiredException(IdentityScope.DECLARED_VALUE))))
                .onErrorResume(e -> {
                    if (e instanceof IdentityRequiredException) {
                        return Mono.error(e);
                    }
                    // D-257 Q3: a registry or a rule that cannot be read never locks everybody out.
                    log.warn("Declared-value rule for {} could not be checked ({}); the person is let through", userId,
                            e.toString());
                    return Mono.empty();
                });
    }
}
