package com.yowyob.tiibntick.core.gofreelancer.adapter.out.chat;

import com.yowyob.tiibntick.core.chat.domain.model.ChatAccess;
import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryQueryUseCase;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.DeliveryAnnouncement;
import com.yowyob.tiibntick.core.delivery.domain.model.entity.AnnouncementResponse;
import com.yowyob.tiibntick.core.gofreelancer.application.service.TenantContextHolder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Negotiation chat: who takes part, whatever the tenant")
class NegotiationParticipationPolicyTest {

    private static final String T = NegotiationParticipationPolicy.CONTEXT_TYPE;

    private final UUID tenant = UUID.randomUUID();
    private final UUID announcementId = UUID.randomUUID();
    private final UUID client = UUID.randomUUID();
    private final UUID personA = UUID.randomUUID();
    private final UUID actorA = UUID.randomUUID();
    private final UUID personB = UUID.randomUUID();
    private final UUID actorB = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();

    private final DeliveryQueryUseCase query = mock(DeliveryQueryUseCase.class);
    private final NegotiationParticipationPolicy policy = new NegotiationParticipationPolicy(query);

    NegotiationParticipationPolicyTest() {
        AnnouncementResponse a = mock(AnnouncementResponse.class);
        when(a.getDeliveryPersonId()).thenReturn(personA);
        AnnouncementResponse b = mock(AnnouncementResponse.class);
        when(b.getDeliveryPersonId()).thenReturn(personB);
        DeliveryAnnouncement announcement = mock(DeliveryAnnouncement.class);
        when(announcement.getClientId()).thenReturn(client);
        when(announcement.getResponses()).thenReturn(List.of(a, b));
        when(query.findAnnouncementTenantId(any())).thenReturn(Mono.empty());
        when(query.findAnnouncementTenantId(announcementId)).thenReturn(Mono.just(tenant));
        when(query.findAnnouncementById(tenant, announcementId)).thenReturn(Mono.just(announcement));
        when(query.resolveActorIdForDeliveryPerson(tenant, personA)).thenReturn(Mono.just(actorA));
        when(query.resolveActorIdForDeliveryPerson(tenant, personB)).thenReturn(Mono.just(actorB));
    }

    @Test
    @DisplayName("only the NEGOTIATION context is ruled by this policy")
    void supports() {
        assertThat(policy.supports(T)).isTrue();
        assertThat(policy.supports("TICKET")).isFalse();
    }

    @Test
    @DisplayName("the client reaches the thread of the delivery person they name, with both participants")
    void clientReachesChosenThread() {
        StepVerifier.create(policy.authorize(T, announcementId, client, personA)).assertNext(access -> {
            assertThat(access.role()).isEqualTo("CLIENT");
            assertThat(access.threadId()).isEqualTo(actorA);
            assertThat(access.participants()).extracting(p -> p.userId()).containsExactlyInAnyOrder(client, actorA);
        }).verifyComplete();
    }

    @Test
    @DisplayName("a delivery person gets their own thread, whoever they pretend to talk to")
    void freelancerGetsOwnThread() {
        StepVerifier.create(policy.authorize(T, announcementId, actorA, personB)).assertNext(access -> {
            assertThat(access.role()).isEqualTo("FREELANCER");
            assertThat(access.threadId()).isEqualTo(actorA);
            assertThat(access.others(actorA)).extracting(p -> p.userId()).containsExactly(client);
        }).verifyComplete();
    }

    @Test
    @DisplayName("the client must name a delivery person who really answered")
    void clientMustNameAnAnswerer() {
        StepVerifier.create(policy.authorize(T, announcementId, client, null))
                .expectError(IllegalArgumentException.class).verify();
        StepVerifier.create(policy.authorize(T, announcementId, client, UUID.randomUUID()))
                .expectError(AccessDeniedException.class).verify();
    }

    @Test
    @DisplayName("one account that is both the client and an answerer, naming nobody, is on the answering side (no 400)")
    void clientWhoAnsweredHisOwnAnnouncement() {
        // the answerer "personA" is the client's own account
        when(query.resolveActorIdForDeliveryPerson(tenant, personA)).thenReturn(Mono.just(client));
        StepVerifier.create(policy.authorize(T, announcementId, client, null)).assertNext(access -> {
            assertThat(access.role()).isEqualTo("FREELANCER");
            assertThat(access.threadId()).isEqualTo(client);
        }).verifyComplete();
        // naming the courier still opens the client side
        StepVerifier.create(policy.authorize(T, announcementId, client, personA)).assertNext(access ->
                assertThat(access.role()).isEqualTo("CLIENT")).verifyComplete();
    }

    @Test
    @DisplayName("a stranger is refused, and so is an announcement that does not exist")
    void strangerAndUnknown() {
        StepVerifier.create(policy.authorize(T, announcementId, stranger, null)).expectError(AccessDeniedException.class).verify();
        StepVerifier.create(policy.threads(T, announcementId, stranger)).expectError(AccessDeniedException.class).verify();
        UUID unknown = UUID.randomUUID();
        when(query.findAnnouncementById(any(), any())).thenReturn(Mono.empty());
        StepVerifier.create(policy.authorize(T, unknown, client, personA)).expectError(IllegalArgumentException.class).verify();
    }

    @Test
    @DisplayName("an announcement of a tenant the caller is not in is reached by its own id; unknown ids fall back to the market tenant")
    void tenantIsResolvedByTheAnnouncement() {
        StepVerifier.create(policy.authorize(T, announcementId, client, personA)).expectNextCount(1).verifyComplete();
        UUID elsewhere = UUID.randomUUID();
        when(query.findAnnouncementById(TenantContextHolder.marketTenant(), elsewhere)).thenReturn(Mono.empty());
        StepVerifier.create(policy.authorize(T, elsewhere, client, personA)).expectError(IllegalArgumentException.class).verify();
    }

    @Test
    @DisplayName("the client lists one thread per answerer, a delivery person only their own")
    void threads() {
        StepVerifier.create(policy.threads(T, announcementId, client).collectList()).assertNext(list -> assertThat(list)
                .extracting(t -> t.key(), t -> t.threadId())
                .containsExactlyInAnyOrder(org.assertj.core.groups.Tuple.tuple(personA, actorA),
                        org.assertj.core.groups.Tuple.tuple(personB, actorB))).verifyComplete();
        StepVerifier.create(policy.threads(T, announcementId, actorB).collectList()).assertNext(list -> assertThat(list)
                .singleElement().satisfies(t -> assertThat(t.threadId()).isEqualTo(actorB))).verifyComplete();
    }

    @Test
    @DisplayName("the access carries the roles the screens expect")
    void roles() {
        ChatAccess access = policy.authorize(T, announcementId, client, personA).block();
        assertThat(access.participants()).extracting(p -> p.role()).containsExactlyInAnyOrder("CLIENT", "FREELANCER");
    }
}
