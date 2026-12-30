package com.yowyob.tiibntick.core.notify.infrastructure.adapter.recipient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.actor.application.port.out.IFreelancerRepository;
import com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository;
import com.yowyob.tiibntick.core.actor.domain.model.FreelancerProfile;
import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import reactor.core.publisher.Mono;

@DisplayName("Organization / actor id → person to write to")
class ActorCoreOrgRecipientAdapterTest {

    private final IFreelancerRepository freelancers = mock(IFreelancerRepository.class);
    private final ITntUserRepository users = mock(ITntUserRepository.class);
    private final UUID org = UUID.randomUUID();
    private final UUID actor = UUID.randomUUID();
    private final UUID person = UUID.randomUUID();
    private final TntUser personRow = user(person);

    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> provider(T bean) {
        ObjectProvider<T> p = mock(ObjectProvider.class);
        when(p.getIfAvailable()).thenReturn(bean);
        return p;
    }

    private static TntUser user(UUID id) {
        TntUser u = mock(TntUser.class);
        when(u.userId()).thenReturn(id);
        return u;
    }

    private ActorCoreOrgRecipientAdapter adapter() {
        return new ActorCoreOrgRecipientAdapter(provider(freelancers), provider(users));
    }

    @Test
    @DisplayName("the owner of an organization is the person of the OWNER profile's Kernel actor")
    void owner() {
        FreelancerProfile owner = mock(FreelancerProfile.class);
        when(owner.actorId()).thenReturn(actor);
        when(freelancers.findOwnerByOrgId(org)).thenReturn(Mono.just(owner));
        when(users.findByKernelActorId(actor)).thenReturn(Mono.just(personRow));

        assertThat(adapter().ownerOf(org).block(Duration.ofSeconds(5))).isEqualTo(person);
    }

    @Test
    @DisplayName("an id that is already an account id is accepted as it is")
    void accountId() {
        when(users.findByKernelActorId(person)).thenReturn(Mono.empty());
        when(users.findById(person)).thenReturn(Mono.just(personRow));

        assertThat(adapter().personOf(person).block(Duration.ofSeconds(5))).isEqualTo(person);
    }

    @Test
    @DisplayName("nobody found, a read error or missing registries: empty, never an error")
    void nobody() {
        when(freelancers.findOwnerByOrgId(org)).thenReturn(Mono.empty());
        assertThat(adapter().ownerOf(org).blockOptional(Duration.ofSeconds(5))).isEmpty();

        when(users.findByKernelActorId(actor)).thenReturn(Mono.error(new IllegalStateException("db down")));
        assertThat(adapter().personOf(actor).blockOptional(Duration.ofSeconds(5))).isEmpty();

        ActorCoreOrgRecipientAdapter without = new ActorCoreOrgRecipientAdapter(provider(null), provider(null));
        assertThat(without.ownerOf(org).blockOptional(Duration.ofSeconds(5))).isEmpty();
        assertThat(without.personOf(actor).blockOptional(Duration.ofSeconds(5))).isEmpty();
        assertThat(adapter().ownerOf(null).blockOptional(Duration.ofSeconds(5))).isEmpty();
        verifyNoInteractions(mock(ITntUserRepository.class));
    }
}
