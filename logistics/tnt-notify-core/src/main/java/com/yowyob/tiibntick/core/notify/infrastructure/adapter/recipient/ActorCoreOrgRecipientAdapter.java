package com.yowyob.tiibntick.core.notify.infrastructure.adapter.recipient;

import com.yowyob.tiibntick.core.actor.application.port.out.IFreelancerRepository;
import com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository;
import com.yowyob.tiibntick.core.actor.domain.model.FreelancerProfile;
import com.yowyob.tiibntick.core.notify.application.port.out.IOrgRecipientPort;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import reactor.core.publisher.Mono;

/**
 * Finds the person behind an organization or an actor with the registries of {@code tnt-actor-core}: the OWNER profile of
 * the organization gives a Kernel actor id, the person registry ({@code tnt_user.kernel_actor_id}) gives the account.
 * Repositories are looked up lazily, so the adapter exists even in a context without them (it then finds nobody).
 */
public class ActorCoreOrgRecipientAdapter implements IOrgRecipientPort {

    private static final Logger log = LoggerFactory.getLogger(ActorCoreOrgRecipientAdapter.class);

    private final ObjectProvider<IFreelancerRepository> freelancers;
    private final ObjectProvider<ITntUserRepository> users;

    public ActorCoreOrgRecipientAdapter(ObjectProvider<IFreelancerRepository> freelancers,
                                        ObjectProvider<ITntUserRepository> users) {
        this.freelancers = freelancers;
        this.users = users;
    }

    @Override
    public Mono<UUID> ownerOf(UUID organizationId) {
        IFreelancerRepository repository = freelancers.getIfAvailable();
        if (organizationId == null || repository == null) {
            return Mono.empty();
        }
        return repository.findOwnerByOrgId(organizationId)
                .map(FreelancerProfile::actorId)
                .flatMap(this::personOf)
                .onErrorResume(e -> {
                    log.warn("Owner of organization {} not readable: {}", organizationId, e.toString());
                    return Mono.empty();
                });
    }

    @Override
    public Mono<UUID> personOf(UUID actorOrUserId) {
        ITntUserRepository repository = users.getIfAvailable();
        if (actorOrUserId == null || repository == null) {
            return Mono.empty();
        }
        return repository.findByKernelActorId(actorOrUserId)
                .map(u -> u.userId())
                .switchIfEmpty(Mono.defer(() -> repository.findById(actorOrUserId).map(u -> u.userId())))
                .onErrorResume(e -> {
                    log.warn("Person behind {} not readable: {}", actorOrUserId, e.toString());
                    return Mono.empty();
                });
    }
}
