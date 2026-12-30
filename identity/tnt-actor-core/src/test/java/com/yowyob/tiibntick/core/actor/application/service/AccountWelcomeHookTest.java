package com.yowyob.tiibntick.core.actor.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.actor.adapter.out.user.ActorCoreAccountDirectory;
import com.yowyob.tiibntick.core.actor.application.port.out.IAccountWelcomePort;
import com.yowyob.tiibntick.core.actor.application.port.out.IClientProfileRepository;
import com.yowyob.tiibntick.core.actor.application.port.out.IDelivererRepository;
import com.yowyob.tiibntick.core.actor.application.port.out.IFreelancerRepository;
import com.yowyob.tiibntick.core.actor.application.port.out.IRelayOperatorRepository;
import com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository;
import com.yowyob.tiibntick.core.actor.domain.model.ClientProfile;
import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import com.yowyob.tiibntick.core.auth.domain.model.AccountStatus;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/**
 * The first of the two welcome messages (D-262 Q6): sent once, when the registry creates the person's row; never to a
 * person who already holds a profile (the registry going live is not a sign-up); never at the cost of the request.
 */
@DisplayName("Account welcome: first sight of a person")
class AccountWelcomeHookTest {

    private final UUID tenant = UUID.randomUUID();
    private final UUID user = UUID.randomUUID();
    private final UUID actor = UUID.randomUUID();
    private final List<IAccountWelcomePort.Registered> sent = new ArrayList<>();
    private final IClientProfileRepository clients = mock(IClientProfileRepository.class);
    private final IDelivererRepository deliverers = mock(IDelivererRepository.class);
    private final IFreelancerRepository freelancers = mock(IFreelancerRepository.class);
    private final IRelayOperatorRepository relayOperators = mock(IRelayOperatorRepository.class);
    private boolean portFails;

    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> provider(T bean) {
        ObjectProvider<T> p = mock(ObjectProvider.class);
        when(p.getIfAvailable()).thenReturn(bean);
        return p;
    }

    @BeforeEach
    void noProfileAnywhere() {
        when(clients.findFirstByActorId(any())).thenReturn(Mono.empty());
        when(deliverers.findFirstByActorId(any())).thenReturn(Mono.empty());
        when(freelancers.findFirstByActorId(any())).thenReturn(Mono.empty());
        when(relayOperators.findFirstByActorId(any())).thenReturn(Mono.empty());
    }

    private AccountWelcomeHook hook() {
        IAccountWelcomePort port = r -> {
            if (portFails) {
                return Mono.error(new IllegalStateException("notify down"));
            }
            sent.add(r);
            return Mono.empty();
        };
        return new AccountWelcomeHook(provider(port), provider(clients), provider(deliverers), provider(freelancers),
                provider(relayOperators));
    }

    @Test
    @DisplayName("a brand-new person is welcomed once, in the background")
    void newPersonIsWelcomed() {
        StepVerifier.create(hook().registered(tenant, user, actor, "go")).verifyComplete();
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(sent).singleElement().satisfies(r -> {
            assertThat(r.userId()).isEqualTo(user);
            assertThat(r.tenantId()).isEqualTo(tenant);
            assertThat(r.platform()).isEqualTo("go");
        }));
    }

    @Test
    @DisplayName("a person who already holds a profile (account older than the registry) is not welcomed")
    void existingMemberIsNotWelcomed() {
        when(deliverers.findFirstByActorId(actor)).thenReturn(Mono.just(mock(com.yowyob.tiibntick.core.actor.domain.model.DelivererProfile.class)));
        StepVerifier.create(hook().registered(tenant, user, actor, "go")).verifyComplete();
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> Thread.sleep(300));
        assertThat(sent).isEmpty();
    }

    @Test
    @DisplayName("a registry that cannot tell is not a reason to welcome someone twice")
    void unreadableRegistryMeansNoWelcome() {
        when(clients.findFirstByActorId(any())).thenReturn(Mono.error(new IllegalStateException("db down")));
        StepVerifier.create(hook().registered(tenant, user, actor, "go")).verifyComplete();
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> Thread.sleep(300));
        assertThat(sent).isEmpty();
    }

    @Test
    @DisplayName("without the actor claim the person cannot be checked: welcomed")
    void unknownActorIsWelcomed() {
        StepVerifier.create(hook().registered(tenant, user, null, null)).verifyComplete();
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(sent).hasSize(1));
    }

    @Test
    @DisplayName("a failing notification module never fails the request")
    void failingPortNeverFailsTheRequest() {
        portFails = true;
        StepVerifier.create(hook().registered(tenant, user, actor, "go")).verifyComplete();
    }

    @Test
    @DisplayName("no notification module at all: nothing happens")
    void noPort() {
        AccountWelcomeHook none = new AccountWelcomeHook(provider(null), provider(clients), provider(deliverers),
                provider(freelancers), provider(relayOperators));
        StepVerifier.create(none.registered(tenant, user, actor, "go")).verifyComplete();
    }

    // ── the directory: only the request that creates the row triggers it ────────────────────────────

    private TntUser row() {
        return new TntUser(user, Instant.now(), tenant, "go", Instant.now(), actor, AccountStatus.ACTIVE, null,
                Instant.now(), null, null, "PENDING", null, null, null, null, null, 1);
    }

    @Test
    @DisplayName("the account directory welcomes on creation only, and still answers the gate")
    void directoryWelcomesOnCreationOnly() {
        ITntUserRepository users = mock(ITntUserRepository.class);
        when(users.touchReporting(any(), any(), any(), any()))
                .thenReturn(Mono.just(new ITntUserRepository.Touched(row(), true)))
                .thenReturn(Mono.just(new ITntUserRepository.Touched(row(), false)));
        ActorCoreAccountDirectory directory = new ActorCoreAccountDirectory(users);
        directory.setWelcome(hook());

        StepVerifier.create(directory.touch(user, tenant, actor, "go"))
                .assertNext(s -> assertThat(s.status()).isEqualTo(AccountStatus.ACTIVE)).verifyComplete();
        StepVerifier.create(directory.touch(user, tenant, actor, "go")).expectNextCount(1).verifyComplete();

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(sent).hasSize(1));
    }

    @Test
    @DisplayName("a welcome that fails never blocks the account gate")
    void directoryIsNotBlockedByAFailingWelcome() {
        portFails = true;
        ITntUserRepository users = mock(ITntUserRepository.class);
        when(users.touchReporting(any(), any(), any(), any()))
                .thenReturn(Mono.just(new ITntUserRepository.Touched(row(), true)));
        ActorCoreAccountDirectory directory = new ActorCoreAccountDirectory(users);
        directory.setWelcome(hook());
        StepVerifier.create(directory.touch(user, tenant, actor, "go")).expectNextCount(1).verifyComplete();
    }
}
