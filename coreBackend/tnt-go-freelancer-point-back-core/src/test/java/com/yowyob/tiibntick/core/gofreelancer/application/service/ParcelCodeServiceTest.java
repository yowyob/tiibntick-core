package com.yowyob.tiibntick.core.gofreelancer.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.chat.application.port.in.ChatUseCase;
import com.yowyob.tiibntick.core.chat.application.port.in.ChatUseCase.SealedCode;
import com.yowyob.tiibntick.core.chat.application.service.ChatMessageView;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.chat.ParcelParticipationPolicy;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IRelayStepCodeStore;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayStepCode;
import com.yowyob.tiibntick.core.gofreelancer.application.service.ParcelCodeService.CodeKind;
import com.yowyob.tiibntick.core.gofreelancer.application.service.ParcelCodeService.Target;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@DisplayName("Parcel codes through the chat — four directions, one holder each (D-270, D-271)")
class ParcelCodeServiceTest {

    private final UUID deliveryId = UUID.randomUUID(), needId = UUID.randomUUID(), owner = UUID.randomUUID(),
            courier = UUID.randomUUID(), recipient = UUID.randomUUID(), clerk = UUID.randomUUID(),
            relayId = UUID.randomUUID(), relayHub = UUID.randomUUID(), otherRelay = UUID.randomUUID(),
            nextCourier = UUID.randomUUID();

    private final ParcelParties parties = mock(ParcelParties.class);
    private final ChatUseCase chat = mock(ChatUseCase.class);
    private final HandoverCodeCipher cipher = new HandoverCodeCipher("a-test-secret-for-the-parcel-codes");
    private final DeliveryOtpService otp = mock(DeliveryOtpService.class);
    private final RelayStepCodeService relayCodes = mock(RelayStepCodeService.class);
    private final RelayPointAccessGuard guard = mock(RelayPointAccessGuard.class);
    private final IRelayStepCodeStore store = mock(IRelayStepCodeStore.class);
    private final GofpFreelancerRepository freelancers = mock(GofpFreelancerRepository.class);
    private final GofpUserRepository users = mock(GofpUserRepository.class);
    private final ParcelCodeService service =
            new ParcelCodeService(parties, chat, cipher, otp, relayCodes, guard, store, freelancers, users);

    private final TntSecurityContext ctx = TntSecurityContext.builder().userId(clerk).tenantId(UUID.randomUUID()).build();
    private final Delivery delivery = new Delivery();
    private final GofpRelayPoint point = GofpRelayPoint.builder().id(relayId).coreRelayPointId(relayHub).name("Chez Awa").build();
    private final List<String> sealedTokens = new ArrayList<>();
    private final List<String> traces = new ArrayList<>();
    private final List<String> traceKinds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        delivery.setId(deliveryId);
        status(DeliveryStatus.ASSIGNED, null);
        givenParcel(recipient);
        when(chat.postCode(eq("PARCEL"), eq(deliveryId), any(), any(), anyString())).thenAnswer(inv -> {
            sealedTokens.add(inv.getArgument(4));
            return Mono.just(view());
        });
        when(chat.postSystem(eq("PARCEL"), eq(deliveryId), any(), eq("CODE_SENT"), any(), anyString())).thenAnswer(inv -> {
            traces.add(inv.getArgument(5));
            traceKinds.add(((java.util.Map<String, String>) inv.getArgument(4)).get("kind"));
            return Mono.just(view());
        });
    }

    private void status(DeliveryStatus status, Instant pickedUpAt) {
        delivery.readThrough(status, null, null, null, null, null, null, pickedUpAt, null);
    }

    private void givenParcel(UUID recipientUser) {
        ParcelParties.Context context = new ParcelParties.Context(delivery,
                DeliveryNeed.builder().id(needId).userId(owner).targetRelayPointId(relayId).build(), owner, courier,
                recipientUser, List.of(new ParcelParties.Counter(point, Set.of(clerk))));
        when(parties.ofAnyId(any())).thenReturn(Mono.just(context));
        when(parties.ofDelivery(deliveryId)).thenReturn(Mono.just(context));
    }

    private ChatMessageView view() {
        return new ChatMessageView(UUID.randomUUID(), "PARCEL", deliveryId, UUID.randomUUID(), owner, "CLIENT", null, null,
                "[code]", Instant.now(), null, false, "CODE", null, null, false, List.of(), Map.of());
    }

    private static void assertCoded(Throwable e, int status, String code) {
        assertThat(e).isInstanceOf(CodedStatusException.class);
        assertThat(((CodedStatusException) e).getStatusCode().value()).isEqualTo(status);
        assertThat(((CodedStatusException) e).getCode()).isEqualTo(code);
    }

    private String unsealed(int i) {
        return cipher.decrypt(sealedTokens.get(i));
    }

    // ── owner → courier (pickup) ───────────────────────────────────────

    @Test
    @DisplayName("the owner sends the pickup code to the courier: sealed in a code message, a trace without the code")
    void ownerSendsThePickupCode() {
        when(otp.readHandoverCodes(delivery, true, false)).thenReturn(Mono.just(new DeliveryOtpService.HandoverCodes("482913", null)));

        StepVerifier.create(service.send(needId, owner, null, CodeKind.PICKUP, new Target(courier, null), null, true))
                .assertNext(sent -> {
                    assertThat(sent.kind()).isEqualTo(CodeKind.PICKUP);
                    assertThat(sent.deliveryId()).isEqualTo(deliveryId);
                    assertThat(sent.with()).isEqualTo(courier);
                }).verifyComplete();

        assertThat(sealedTokens).singleElement().satisfies(t -> assertThat(t).doesNotContain("482913"));
        assertThat(unsealed(0)).isEqualTo("PICKUP|" + deliveryId + "|482913");
        assertThat(traces).singleElement().satisfies(t -> assertThat(t).contains("de retrait").doesNotContain("482913"));
        assertThat(traceKinds).containsExactly("PICKUP");
        verify(chat).postCode(eq("PARCEL"), eq(deliveryId), eq(owner), eq(courier), anyString());
    }

    @Test
    @DisplayName("without the acknowledgement of the remote-sending warning, nothing is sent")
    void remoteWarningIsRequired() {
        StepVerifier.create(service.send(needId, owner, null, CodeKind.PICKUP, new Target(courier, null), null, false))
                .expectErrorSatisfies(e -> assertCoded(e, 409, ParcelCodeService.REMOTE_SEND_NOT_ACKNOWLEDGED)).verify();

        verify(chat, never()).postCode(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("only the owner sends the pickup code, and only to the courier")
    void pickupOnlyFromOwnerToCourier() {
        StepVerifier.create(service.send(needId, courier, null, CodeKind.PICKUP, new Target(owner, null), null, true))
                .expectErrorSatisfies(e -> assertCoded(e, 403, ParcelCodeService.CODE_NOT_YOURS)).verify();
        StepVerifier.create(service.send(needId, owner, null, CodeKind.PICKUP, new Target(recipient, null), null, true))
                .expectErrorSatisfies(e -> assertCoded(e, 403, ParcelCodeService.WRONG_CODE_RECIPIENT)).verify();

        verify(chat, never()).postCode(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("once the parcel is picked up, the pickup code is no longer sent")
    void pickupAfterPickupIsRefused() {
        status(DeliveryStatus.PICKED_UP, Instant.now());

        StepVerifier.create(service.send(needId, owner, null, CodeKind.PICKUP, new Target(courier, null), null, true))
                .expectErrorSatisfies(e -> assertCoded(e, 409, ParcelCodeService.STEP_ALREADY_DONE)).verify();
    }

    // ── owner → recipient (delivery) ───────────────────────────────────

    @Test
    @DisplayName("the owner sends the delivery code to the recipient's account")
    void ownerSendsTheDeliveryCodeToTheRecipient() {
        when(otp.readHandoverCodes(delivery, false, true)).thenReturn(Mono.just(new DeliveryOtpService.HandoverCodes(null, "730154")));

        StepVerifier.create(service.send(needId, owner, null, CodeKind.DELIVERY, new Target(recipient, null), null, true))
                .assertNext(sent -> assertThat(sent.with()).isEqualTo(recipient)).verifyComplete();

        assertThat(unsealed(0)).isEqualTo("DELIVERY|" + deliveryId + "|730154");
    }

    @Test
    @DisplayName("the delivery code never goes to the courier, and a recipient without an account gets none")
    void deliveryCodeOnlyForTheRecipient() {
        StepVerifier.create(service.send(needId, owner, null, CodeKind.DELIVERY, new Target(courier, null), null, true))
                .expectErrorSatisfies(e -> assertCoded(e, 403, ParcelCodeService.DELIVERY_CODE_ONLY_FOR_RECIPIENT)).verify();
        givenParcel(null);
        StepVerifier.create(service.send(needId, owner, null, CodeKind.DELIVERY, new Target(recipient, null), null, true))
                .expectErrorSatisfies(e -> assertCoded(e, 409, ParcelCodeService.RECIPIENT_HAS_NO_ACCOUNT)).verify();
        // nobody but the owner sends it from the delivery side: the recipient forwards what he received
        StepVerifier.create(service.send(needId, recipient, null, CodeKind.DELIVERY, new Target(courier, null), null, true))
                .expectErrorSatisfies(e -> assertCoded(e, 403, ParcelCodeService.CODE_NOT_YOURS)).verify();

        verify(chat, never()).postCode(any(), any(), any(), any(), any());
    }

    // ── recipient → courier or final counter (forward) ─────────────────

    private UUID received(String kind, String code) {
        UUID message = UUID.randomUUID();
        when(chat.sealedCode(eq(message), any())).thenAnswer(inv -> Mono.just(new SealedCode(message, owner, "PARCEL", deliveryId,
                UUID.randomUUID(), cipher.encrypt(kind + "|" + deliveryId + "|" + code), Instant.now())));
        return message;
    }

    @Test
    @DisplayName("the recipient hands the delivery code he received to the courier, or to the final counter")
    void recipientForwardsTheDeliveryCode() {
        UUID message = received("DELIVERY", "730154");

        StepVerifier.create(service.forward(message, recipient, new Target(courier, null), true))
                .assertNext(sent -> assertThat(sent.with()).isEqualTo(courier)).verifyComplete();
        StepVerifier.create(service.forward(message, recipient, new Target(null, relayHub), true))
                .assertNext(sent -> assertThat(sent.with()).isEqualTo(relayId)).verifyComplete();

        assertThat(unsealed(0)).endsWith("|730154");
        assertThat(unsealed(1)).endsWith("|730154");
        assertThat(traces).hasSize(2).allSatisfy(t -> assertThat(t).doesNotContain("730154"));
    }

    @Test
    @DisplayName("an intermediate relay never receives the delivery code, nor does a stranger; only the recipient forwards")
    void forwardIsRestricted() {
        UUID message = received("DELIVERY", "730154");
        StepVerifier.create(service.forward(message, recipient, new Target(null, otherRelay), true))
                .expectErrorSatisfies(e -> assertCoded(e, 403, ParcelCodeService.WRONG_CODE_RECIPIENT)).verify();
        StepVerifier.create(service.forward(message, recipient, new Target(owner, null), true))
                .expectErrorSatisfies(e -> assertCoded(e, 403, ParcelCodeService.WRONG_CODE_RECIPIENT)).verify();
        StepVerifier.create(service.forward(message, courier, new Target(owner, null), true))
                .expectErrorSatisfies(e -> assertCoded(e, 403, ParcelCodeService.CODE_NOT_FORWARDABLE)).verify();
        UUID pickup = received("PICKUP", "482913");
        StepVerifier.create(service.forward(pickup, recipient, new Target(courier, null), true))
                .expectErrorSatisfies(e -> assertCoded(e, 403, ParcelCodeService.CODE_NOT_FORWARDABLE)).verify();

        verify(chat, never()).postCode(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("a delivery code is not forwarded once the parcel is delivered")
    void noForwardAfterDelivery() {
        UUID message = received("DELIVERY", "730154");
        status(DeliveryStatus.DELIVERED, null);

        StepVerifier.create(service.forward(message, recipient, new Target(courier, null), true))
                .expectErrorSatisfies(e -> assertCoded(e, 409, ParcelCodeService.STEP_ALREADY_DONE)).verify();
    }

    // ── counter → courier (deposit, exit) ──────────────────────────────

    @SuppressWarnings("unchecked")
    private void counterAllows() {
        when(guard.requireOnPoint(eq(relayHub), any(), any(Predicate.class))).thenReturn(Mono.just(point));
    }

    @Test
    @DisplayName("the counter sends its deposit code to the courier of the parcel")
    void counterSendsTheDepositCode() {
        counterAllows();
        when(relayCodes.read(point, needId)).thenReturn(Mono.just(new RelayStepCodeService.StepCodes(deliveryId, "IN_TRANSIT", "114477", null)));

        StepVerifier.create(service.send(needId, clerk, ctx, CodeKind.DEPOSIT, new Target(courier, null), relayHub, true))
                .assertNext(sent -> assertThat(sent.with()).isEqualTo(courier)).verifyComplete();

        assertThat(unsealed(0)).isEqualTo("DEPOSIT|" + deliveryId + "|114477");
        assertThat(traces).singleElement().satisfies(t -> assertThat(t).contains("de dépôt").doesNotContain("114477"));
        assertThat(traceKinds).containsExactly("DEPOSIT");
    }

    @Test
    @DisplayName("an exit code goes to any delivery person (the next courier), a deposit code only to the parcel's courier")
    void exitToTheNextCourier() {
        counterAllows();
        when(relayCodes.read(point, needId)).thenReturn(Mono.just(new RelayStepCodeService.StepCodes(deliveryId, "AT_RELAY_HUB", null, "902211")));
        when(freelancers.findByCoreUserId(nextCourier)).thenReturn(Mono.just(new GofpFreelancer()));
        when(freelancers.findByCoreUserId(recipient)).thenReturn(Mono.empty());

        StepVerifier.create(service.send(needId, clerk, ctx, CodeKind.EXIT, new Target(nextCourier, null), relayHub, true))
                .assertNext(sent -> assertThat(sent.with()).isEqualTo(nextCourier)).verifyComplete();
        StepVerifier.create(service.send(needId, clerk, ctx, CodeKind.EXIT, new Target(recipient, null), relayHub, true))
                .expectErrorSatisfies(e -> assertCoded(e, 403, ParcelCodeService.WRONG_CODE_RECIPIENT)).verify();
        StepVerifier.create(service.send(needId, clerk, ctx, CodeKind.DEPOSIT, new Target(nextCourier, null), relayHub, true))
                .expectErrorSatisfies(e -> assertCoded(e, 403, ParcelCodeService.WRONG_CODE_RECIPIENT)).verify();

        assertThat(sealedTokens).hasSize(1);
    }

    @Test
    @DisplayName("a code the counter does not hold for this parcel cannot be sent; the counter point is required")
    void counterWithoutTheCode() {
        counterAllows();
        when(relayCodes.read(point, needId)).thenReturn(Mono.just(new RelayStepCodeService.StepCodes(deliveryId, "IN_TRANSIT", null, null)));

        StepVerifier.create(service.send(needId, clerk, ctx, CodeKind.DEPOSIT, new Target(courier, null), relayHub, true))
                .expectErrorSatisfies(e -> assertCoded(e, 409, RelayStepCodeService.NOT_EXPECTED)).verify();
        StepVerifier.create(service.send(needId, clerk, ctx, CodeKind.DEPOSIT, new Target(courier, null), null, true))
                .expectError(IllegalArgumentException.class).verify();
    }

    // ── reveal ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("revealing gives the code while the step is open, and nothing once the step is done")
    void revealIsMaskedOnceTheStepIsDone() {
        UUID message = received("DELIVERY", "730154");

        StepVerifier.create(service.reveal(message, courier)).assertNext(r -> {
            assertThat(r.state()).isEqualTo(ParcelCodeService.OPEN);
            assertThat(r.code()).isEqualTo("730154");
        }).verifyComplete();

        status(DeliveryStatus.DELIVERED, null);
        StepVerifier.create(service.reveal(message, courier)).assertNext(r -> {
            assertThat(r.state()).isEqualTo(ParcelCodeService.DONE);
            assertThat(r.code()).isNull();
        }).verifyComplete();
    }

    @Test
    @DisplayName("a relay code is shown only while it is the open code of the step: consumed or replaced, it is masked")
    void relayCodeMaskedWhenConsumedOrReplaced() {
        UUID message = received("DEPOSIT", "114477");
        RelayStepCode open = new RelayStepCode(UUID.randomUUID(), deliveryId, relayHub, RelayStepCode.Kind.DEPOSIT, "hash",
                cipher.encrypt("114477"), Instant.now(), null);

        when(store.findOpen(deliveryId, RelayStepCode.Kind.DEPOSIT)).thenReturn(Mono.just(open));
        StepVerifier.create(service.reveal(message, courier)).assertNext(r -> assertThat(r.code()).isEqualTo("114477")).verifyComplete();

        when(store.findOpen(deliveryId, RelayStepCode.Kind.DEPOSIT)).thenReturn(Mono.empty());
        StepVerifier.create(service.reveal(message, courier)).assertNext(r -> assertThat(r.state()).isEqualTo(ParcelCodeService.DONE)).verifyComplete();

        RelayStepCode replaced = new RelayStepCode(UUID.randomUUID(), deliveryId, relayHub, RelayStepCode.Kind.DEPOSIT, "hash",
                cipher.encrypt("999999"), Instant.now(), null);
        when(store.findOpen(deliveryId, RelayStepCode.Kind.DEPOSIT)).thenReturn(Mono.just(replaced));
        StepVerifier.create(service.reveal(message, courier)).assertNext(r -> assertThat(r.code()).isNull()).verifyComplete();
    }

    @Test
    @DisplayName("a message whose content is not a sealed code is refused")
    void garbageIsNotACode() {
        UUID message = UUID.randomUUID();
        when(chat.sealedCode(eq(message), any())).thenReturn(Mono.just(new SealedCode(message, owner, "PARCEL", deliveryId,
                UUID.randomUUID(), "not-a-sealed-token", Instant.now())));

        StepVerifier.create(service.reveal(message, courier))
                .expectErrorSatisfies(e -> assertCoded(e, 409, ParcelCodeService.NOT_A_CODE)).verify();
    }

    @Test
    @DisplayName("the screens get the delivery id and the other parties, with their names")
    void partiesForTheScreens() {
        when(users.findByCoreUserId(any())).thenReturn(Mono.empty());

        var view = service.partiesFor(needId, owner).block();

        assertThat(view.deliveryId()).isEqualTo(deliveryId);
        assertThat(view.myRoles()).containsExactly(ParcelParticipationPolicy.OWNER);
        assertThat(view.others()).extracting(ParcelCodeService.PartyView::key).containsExactlyInAnyOrder(courier, recipient, relayId);
        assertThat(view.others().stream().filter(p -> p.key().equals(relayId)).findFirst().get().name()).isEqualTo("Chez Awa");
        StepVerifier.create(service.partiesFor(needId, UUID.randomUUID()))
                .expectError(org.springframework.security.access.AccessDeniedException.class).verify();
    }
}
