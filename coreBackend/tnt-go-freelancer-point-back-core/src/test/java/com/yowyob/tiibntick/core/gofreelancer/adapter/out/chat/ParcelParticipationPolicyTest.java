package com.yowyob.tiibntick.core.gofreelancer.adapter.out.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.chat.domain.model.ChatAccess;
import com.yowyob.tiibntick.core.chat.domain.model.ParticipantRef;
import com.yowyob.tiibntick.core.chat.domain.model.ThreadRef;
import com.yowyob.tiibntick.core.gofreelancer.application.service.ParcelParties;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@DisplayName("Parcel chat — who may talk to whom, one thread per pair (D-270)")
class ParcelParticipationPolicyTest {

    private final UUID deliveryId = UUID.randomUUID(), owner = UUID.randomUUID(), courier = UUID.randomUUID(),
            recipient = UUID.randomUUID(), stranger = UUID.randomUUID(), clerk = UUID.randomUUID(),
            relayId = UUID.randomUUID(), relayHub = UUID.randomUUID();
    private final ParcelParties parties = mock(ParcelParties.class);
    private final ParcelParticipationPolicy policy = new ParcelParticipationPolicy(parties);
    private final String T = ParcelParticipationPolicy.CONTEXT_TYPE;

    private ParcelParties.Context context(UUID recipientUser) {
        Delivery delivery = new Delivery();
        delivery.setId(deliveryId);
        GofpRelayPoint point = GofpRelayPoint.builder().id(relayId).coreRelayPointId(relayHub).name("Chez Awa").build();
        return new ParcelParties.Context(delivery, DeliveryNeed.builder().id(UUID.randomUUID()).userId(owner).build(),
                owner, courier, recipientUser, List.of(new ParcelParties.Counter(point, Set.of(clerk))));
    }

    private void given(UUID recipientUser) {
        when(parties.ofDelivery(deliveryId)).thenReturn(Mono.just(context(recipientUser)));
    }

    @Test
    @DisplayName("the pair owner–courier has one thread, the same from both sides, and only those two are in it")
    void oneThreadPerPair() {
        given(recipient);
        ChatAccess fromOwner = policy.authorize(T, deliveryId, owner, courier).block();
        ChatAccess fromCourier = policy.authorize(T, deliveryId, courier, owner).block();

        assertThat(fromOwner.threadId()).isEqualTo(fromCourier.threadId());
        assertThat(fromOwner.role()).isEqualTo(ParcelParticipationPolicy.OWNER);
        assertThat(fromCourier.role()).isEqualTo(ParcelParticipationPolicy.COURIER);
        assertThat(fromOwner.participants()).extracting(ParticipantRef::userId).containsExactlyInAnyOrder(owner, courier);
    }

    @Test
    @DisplayName("each pair has its own thread: what the owner tells the recipient is not in the courier's thread")
    void pairsAreIsolated() {
        given(recipient);
        UUID withCourier = policy.authorize(T, deliveryId, owner, courier).block().threadId();
        UUID withRecipient = policy.authorize(T, deliveryId, owner, recipient).block().threadId();
        UUID courierRecipient = policy.authorize(T, deliveryId, courier, recipient).block().threadId();

        assertThat(Set.of(withCourier, withRecipient, courierRecipient)).hasSize(3);
        // the courier cannot reach the owner–recipient thread: asking for the recipient gives the courier–recipient one
        assertThat(courierRecipient).isNotEqualTo(withRecipient);
    }

    @Test
    @DisplayName("a stranger neither writes nor lists; an unknown party is refused")
    void strangerRefused() {
        given(recipient);
        StepVerifier.create(policy.authorize(T, deliveryId, stranger, owner)).expectError(AccessDeniedException.class).verify();
        StepVerifier.create(policy.threads(T, deliveryId, stranger)).expectError(AccessDeniedException.class).verify();
        StepVerifier.create(policy.authorize(T, deliveryId, owner, stranger)).expectError(AccessDeniedException.class).verify();
        StepVerifier.create(policy.authorize(T, deliveryId, owner, null)).expectError(IllegalArgumentException.class).verify();
        StepVerifier.create(policy.authorize(T, deliveryId, owner, owner)).expectError(IllegalArgumentException.class).verify();
    }

    @Test
    @DisplayName("the counter is one party: its people share the thread, by relay point id or hub id")
    void counterIsOneParty() {
        given(recipient);
        ChatAccess byPoint = policy.authorize(T, deliveryId, courier, relayId).block();
        ChatAccess byHub = policy.authorize(T, deliveryId, courier, relayHub).block();
        ChatAccess fromClerk = policy.authorize(T, deliveryId, clerk, courier).block();

        assertThat(byPoint.threadId()).isEqualTo(byHub.threadId()).isEqualTo(fromClerk.threadId());
        assertThat(fromClerk.role()).isEqualTo(ParcelParticipationPolicy.COUNTER);
        assertThat(byPoint.participants()).extracting(ParticipantRef::userId).containsExactlyInAnyOrder(courier, clerk);
    }

    @Test
    @DisplayName("a recipient without an account is no party: nobody can talk to them")
    void recipientWithoutAccount() {
        given(null);
        StepVerifier.create(policy.authorize(T, deliveryId, owner, recipient)).expectError(AccessDeniedException.class).verify();
        assertThat(policy.threads(T, deliveryId, owner).map(ThreadRef::key).collectList().block())
                .containsExactlyInAnyOrder(courier, relayId);
    }

    @Test
    @DisplayName("threads: the caller sees one thread per other party, keyed by who it is with")
    void threadsListEveryOtherParty() {
        given(recipient);
        List<ThreadRef> mine = policy.threads(T, deliveryId, courier).collectList().block();

        assertThat(mine).extracting(ThreadRef::key).containsExactlyInAnyOrder(owner, recipient, relayId);
        assertThat(mine.stream().filter(t -> t.key().equals(owner)).findFirst().get().threadId())
                .isEqualTo(policy.authorize(T, deliveryId, owner, courier).block().threadId());
    }
}
