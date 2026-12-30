package com.yowyob.tiibntick.core.delivery.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.auth.application.port.out.IDeliveryOpsRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.model.DeliveryOpsRules;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.CompleteDeliveryCommand;
import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryPersonRepository;
import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryProofRepository;
import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryRecipientPort;
import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.delivery.domain.exception.ProofRequiredException;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Delivery;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.DeliveryPerson;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Parcel;
import com.yowyob.tiibntick.core.delivery.domain.model.entity.DeliveryProofRecord;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.access.AccessDeniedException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/** D-371: the proof of delivery kept by the Core — gate, writing, reading rights, freezing. */
@SuppressWarnings("unchecked")
class CoreDeliveryProofServiceTest {

    static final UUID TENANT = UUID.randomUUID();
    static final UUID DELIVERY = UUID.randomUUID();
    static final UUID PARCEL = UUID.randomUUID();
    static final UUID SENDER = UUID.randomUUID();
    static final UUID COURIER_PROFILE = UUID.randomUUID();
    static final UUID COURIER_ACTOR = UUID.randomUUID();
    static final UUID RECIPIENT = UUID.randomUUID();
    static final UUID STRANGER = UUID.randomUUID();

    DeliveryProofRepository proofs = mock(DeliveryProofRepository.class);
    DeliveryRepository deliveries = mock(DeliveryRepository.class);
    DeliveryPersonRepository persons = mock(DeliveryPersonRepository.class);
    IDeliveryOpsRulesPolicy policy = mock(IDeliveryOpsRulesPolicy.class);
    DeliveryRecipientPort recipientPort = mock(DeliveryRecipientPort.class);
    ObjectProvider<IDeliveryOpsRulesPolicy> rules = mock(ObjectProvider.class);
    ObjectProvider<DeliveryRecipientPort> recipients = mock(ObjectProvider.class);
    Delivery delivery = mock(Delivery.class);
    Parcel parcel = mock(Parcel.class);
    CoreDeliveryProofService service;

    @BeforeEach
    void setUp() {
        when(rules.getIfAvailable()).thenReturn(policy);
        when(recipients.getIfAvailable()).thenReturn(recipientPort);
        when(delivery.getId()).thenReturn(DELIVERY);
        when(delivery.getParcel()).thenReturn(parcel);
        when(parcel.getId()).thenReturn(PARCEL);
        when(delivery.getSenderId()).thenReturn(SENDER);
        when(delivery.getDeliveryPersonId()).thenReturn(COURIER_PROFILE);
        when(deliveries.findById(TENANT, DELIVERY)).thenReturn(Mono.just(delivery));
        when(persons.findByActorId(any(), any())).thenReturn(Mono.empty());
        when(recipientPort.isRecipient(any(), any(), any())).thenReturn(Mono.just(false));
        service = new CoreDeliveryProofService(proofs, deliveries, persons, rules, recipients,
                Clock.fixed(Instant.parse("2026-12-25T10:00:00Z"), ZoneOffset.UTC));
    }

    private static DeliveryOpsRules required(boolean on) {
        return new DeliveryOpsRules(on, 10, new BigDecimal("50000"), new BigDecimal("100000"), "XAF");
    }

    private static CompleteDeliveryCommand cmd(String photo, String source, Double lat, Double lng) {
        return new CompleteDeliveryCommand(TENANT, DELIVERY, COURIER_PROFILE, photo, null, null, lat, lng, null, null,
                null, source);
    }

    private static DeliveryProofRecord stored(boolean frozen) {
        return new DeliveryProofRecord(UUID.randomUUID(), TENANT, DELIVERY, PARCEL, "https://p/1.jpg", null, null,
                null, null, null, 3.8, 11.5, COURIER_PROFILE, "CORE", Instant.now(), frozen, null,
                frozen ? UUID.randomUUID() : null);
    }

    @Test
    void switchOffNeverRefusesAClosureWithoutProof() {
        when(policy.deliveryOpsRulesOf(TENANT)).thenReturn(Mono.just(required(false)));
        StepVerifier.create(service.requireWhenAsked(cmd(null, "CORE", null, null))).verifyComplete();
    }

    @Test
    void switchOnRefusesAClosureWithoutPhotoNorSignature() {
        when(policy.deliveryOpsRulesOf(TENANT)).thenReturn(Mono.just(required(true)));
        StepVerifier.create(service.requireWhenAsked(cmd(null, "CORE", 3.8, 11.5)))
                .expectError(ProofRequiredException.class).verify();
    }

    @Test
    void switchOnAcceptsAClosureWithAPhotoAndTheRelayCodeRetrieval() {
        when(policy.deliveryOpsRulesOf(TENANT)).thenReturn(Mono.just(required(true)));
        StepVerifier.create(service.requireWhenAsked(cmd("https://p/1.jpg", "CORE", null, null))).verifyComplete();
        StepVerifier.create(service.requireWhenAsked(cmd(null, CoreDeliveryProofService.SOURCE_RELAY_CODE, null, null)))
                .verifyComplete();
    }

    @Test
    void anUnreadableRuleNeverBlocksAClosure() {
        when(policy.deliveryOpsRulesOf(TENANT)).thenReturn(Mono.error(new IllegalStateException("db down")));
        StepVerifier.create(service.requireWhenAsked(cmd(null, "CORE", null, null))).verifyComplete();
    }

    @Test
    void recordWritesPhotoPositionAuthorAndInstant() {
        when(proofs.saveOnce(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        StepVerifier.create(service.record(delivery, cmd("https://p/1.jpg", "GO", 3.8, 11.5))).verifyComplete();
        ArgumentCaptor<DeliveryProofRecord> c = ArgumentCaptor.forClass(DeliveryProofRecord.class);
        verify(proofs).saveOnce(c.capture());
        DeliveryProofRecord r = c.getValue();
        assertThat(r.deliveryId()).isEqualTo(DELIVERY);
        assertThat(r.parcelId()).isEqualTo(PARCEL);
        assertThat(r.photoUrl()).isEqualTo("https://p/1.jpg");
        assertThat(r.gpsLat()).isEqualTo(3.8);
        assertThat(r.authorId()).isEqualTo(COURIER_PROFILE);
        assertThat(r.source()).isEqualTo("GO");
        assertThat(r.capturedAt()).isEqualTo(Instant.parse("2026-12-25T10:00:00Z"));
        assertThat(r.frozen()).isFalse();
    }

    @Test
    void recordWritesNothingWithoutAnyEvidenceOrPosition() {
        StepVerifier.create(service.record(delivery, cmd(null, "CORE", null, null))).verifyComplete();
        verify(proofs, never()).saveOnce(any());
    }

    @Test
    void recordDefaultsTheSourceToCore() {
        when(proofs.saveOnce(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        StepVerifier.create(service.record(delivery, cmd("https://p/1.jpg", null, null, null))).verifyComplete();
        ArgumentCaptor<DeliveryProofRecord> c = ArgumentCaptor.forClass(DeliveryProofRecord.class);
        verify(proofs).saveOnce(c.capture());
        assertThat(c.getValue().source()).isEqualTo("CORE");
        assertThat(c.getValue().gpsLat()).isNull();
    }

    @Test
    void senderCourierRecipientAndStaffReadTheProof() {
        when(proofs.findByDeliveryId(DELIVERY)).thenReturn(Mono.just(stored(true)));
        when(recipientPort.isRecipient(TENANT, DELIVERY, RECIPIENT)).thenReturn(Mono.just(true));
        DeliveryPerson courier = mock(DeliveryPerson.class);
        when(courier.getId()).thenReturn(COURIER_PROFILE);
        when(persons.findByActorId(TENANT, COURIER_ACTOR)).thenReturn(Mono.just(courier));

        StepVerifier.create(service.read(TENANT, DELIVERY, SENDER, Set.of()))
                .assertNext(v -> assertThat(v.frozenDisputeId()).as("hidden from the parties").isNull())
                .verifyComplete();
        StepVerifier.create(service.read(TENANT, DELIVERY, COURIER_ACTOR, Set.of())).expectNextCount(1).verifyComplete();
        StepVerifier.create(service.read(TENANT, DELIVERY, RECIPIENT, Set.of())).expectNextCount(1).verifyComplete();
        StepVerifier.create(service.read(TENANT, DELIVERY, STRANGER, Set.of("dispute:resolve")))
                .assertNext(v -> assertThat(v.frozenDisputeId()).as("shown to the staff").isNotNull())
                .verifyComplete();
    }

    @Test
    void aStrangerIsRefused() {
        when(proofs.findByDeliveryId(DELIVERY)).thenReturn(Mono.just(stored(false)));
        StepVerifier.create(service.read(TENANT, DELIVERY, STRANGER, Set.of("delivery:read")))
                .expectError(AccessDeniedException.class).verify();
        StepVerifier.create(service.read(TENANT, DELIVERY, null, Set.of()))
                .expectError(AccessDeniedException.class).verify();
    }

    @Test
    void aDeliveryWithoutProofIsNotFound() {
        when(proofs.findByDeliveryId(DELIVERY)).thenReturn(Mono.empty());
        StepVerifier.create(service.read(TENANT, DELIVERY, SENDER, Set.of()))
                .expectErrorSatisfies(e -> assertThat(e).hasMessageContaining("404")).verify();
    }

    @Test
    void freezeAndReleaseNeverFailTheDispute() {
        UUID dispute = UUID.randomUUID();
        when(proofs.freezeByParcel(any(), any(), any())).thenReturn(Mono.error(new IllegalStateException("x")));
        when(proofs.unfreezeByDispute(dispute)).thenReturn(Mono.error(new IllegalStateException("x")));
        StepVerifier.create(service.freezeForDispute(PARCEL, dispute)).verifyComplete();
        StepVerifier.create(service.releaseAfterDispute(dispute)).verifyComplete();
        StepVerifier.create(service.freezeForDispute(null, dispute)).verifyComplete();
    }
}
