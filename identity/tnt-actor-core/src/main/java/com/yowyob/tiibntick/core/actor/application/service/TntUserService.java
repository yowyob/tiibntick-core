package com.yowyob.tiibntick.core.actor.application.service;

import com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository;
import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import java.util.UUID;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/** Use cases on the person registry that are not sanctions or identity review (those come with their own services). */
@Service
public class TntUserService {

    private final ITntUserRepository users;
    private final com.yowyob.tiibntick.core.auth.application.port.out.ITntAccountDirectory directory;

    public TntUserService(ITntUserRepository users) {
        this(users, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public TntUserService(ITntUserRepository users,
                          com.yowyob.tiibntick.core.auth.application.port.out.ITntAccountDirectory directory) {
        this.users = users;
        this.directory = directory;
    }

    /** The signed-in person's own row; empty when the person was never recorded (see {@link #meOrRegister}). */
    public Mono<TntUser> me(UUID userId) {
        return users.findById(userId);
    }

    /**
     * The signed-in person's own row. Behind the gate (OBSERVE or ENFORCE) the person is recorded before the route is
     * reached; with the gate OFF (D-313) nobody is, so the row is created here exactly as the gate would have created it
     * (same registry call), and a first call never answers 404. Empty only for a token without a tenant, which cannot be
     * placed in the registry.
     */
    public Mono<TntUser> meOrRegister(com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity identity) {
        return users.findById(identity.userId()).switchIfEmpty(Mono.defer(() -> {
            if (directory == null || identity.tenantId() == null) {
                return Mono.empty();
            }
            return directory.touch(identity, null).then(users.findById(identity.userId()));
        }));
    }

    /** The person accepts the terms of {@code version} (1 to 16 characters, no spaces): MET-011. */
    public Mono<TntUser> acceptTerms(UUID userId, String version) {
        String v = version == null ? "" : version.trim();
        if (v.isEmpty() || v.length() > 16 || v.chars().anyMatch(Character::isWhitespace)) {
            return Mono.error(new IllegalArgumentException("The terms version must be 1 to 16 characters, no spaces"));
        }
        return users.acceptTerms(userId, v);
    }

    /** Same, from the three values (the caller is the registry or a test, never a controller reading the actor id). */
    public Mono<TntUser> meOrRegister(UUID userId, UUID tenantId, UUID kernelActorId) {
        return users.findById(userId).switchIfEmpty(Mono.defer(() -> {
            if (directory == null || tenantId == null) {
                return Mono.empty();
            }
            return directory.touch(userId, tenantId, kernelActorId, null).then(users.findById(userId));
        }));
    }
}
