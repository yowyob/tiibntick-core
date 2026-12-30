package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.auth.application.port.out.IParcelRulesPolicy;
import com.yowyob.tiibntick.core.auth.domain.model.ParcelRules;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.RecipientChangeJournalPort;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RecipientChange;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RecipientMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.access.AccessDeniedException;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("The sender changes the recipient (D-315 Q7)")
class RecipientChangeServiceTest {

    private final UUID tenant = UUID.randomUUID(), owner = UUID.randomUUID(), needId = UUID.randomUUID(),
            deliveryId = UUID.randomUUID();
    private final IDeliveryNeedRepository needs = mock(IDeliveryNeedRepository.class);
    private final DeliveryRepository deliveries = mock(DeliveryRepository.class);
    private final RecipientDesignationService designations = mock(RecipientDesignationService.class);
    private final DeliveryOtpService otp = mock(DeliveryOtpService.class);
    private final RecipientNotificationService notifications = mock(RecipientNotificationService.class);
    private final RecipientChangeJournalPort journal = mock(RecipientChangeJournalPort.class);
    @SuppressWarnings("unchecked")
    private final ObjectProvider<IParcelRulesPolicy> rules = mock(ObjectProvider.class);
    private final IParcelRulesPolicy policy = mock(IParcelRulesPolicy.class);
    private RecipientChangeService service;
    private DeliveryNeed need;
    private Delivery delivery;

    @BeforeEach
    void setUp() {
        service = new RecipientChangeService(needs, deliveries, designations, otp, notifications, journal, rules);
        when(rules.getIfAvailable()).thenReturn(policy);
        when(policy.rulesOf(tenant)).thenReturn(Mono.just(new ParcelRules(new BigDecimal("750"), "XAF")));
        need = DeliveryNeed.builder().id(needId).userId(owner).recipientMode(RecipientMode.EXTERNAL)
                .recipientFirstName("Awa").recipientEmail("awa@example.org").build();
        need.markNotNew();
        delivery = new Delivery();
        delivery.setId(deliveryId);
        delivery.setDeliveryNeedId(needId);
        delivery.readThrough(DeliveryStatus.ASSIGNED, UUID.randomUUID(), null, null, null, null, null, null, null);
        delivery.setDeliveryOtpHash("hash");
        when(needs.findById(needId)).thenReturn(Mono.just(need));
        when(needs.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(deliveries.findByDeliveryNeedId(needId)).thenReturn(Mono.just(delivery));
        when(journal.record(any())).thenReturn(Mono.empty());
        when(notifications.audienceOf(any())).thenReturn(Mono.just(new RecipientNotificationService.Audience(
                RecipientMode.EXTERNAL, null, "awa@example.org", null, "fr")));
        when(notifications.onRecipientChanged(any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        when(otp.reissueDeliveryCode(any())).thenReturn(Mono.just("654321"));
        when(designations.designate(eq(owner), any())).thenReturn(Mono.just(new RecipientDesignationService.Designation(
                RecipientMode.EXTERNAL, null, "Paul", null, "paul@example.org", null, null, null)));
    }

    private RecipientDesignationService.Typed typed() {
        return new RecipientDesignationService.Typed("EXTERNAL", null, "Paul", null, "paul@example.org", null, null, null);
    }

    @Test
    @DisplayName("before the pickup it is free: no supplement asked, a journal line without fee, a new code for the new recipient")
    void beforePickupIsFree() {
        var result = service.change(tenant, needId, owner, typed(), null, false).block();

        assertThat(result.phase()).isEqualTo(RecipientChange.BEFORE_PICKUP);
        assertThat(result.feeAmount()).isEqualByComparingTo("0");
        assertThat(result.feeStatus()).isEqualTo("NONE");
        assertThat(need.getRecipientEmail()).isEqualTo("paul@example.org");
        ArgumentCaptor<RecipientChange> line = ArgumentCaptor.forClass(RecipientChange.class);
        verify(journal).record(line.capture());
        assertThat(line.getValue().beforeSnapshot()).contains("a***@example.org").doesNotContain("awa@example.org");
        assertThat(line.getValue().afterSnapshot()).contains("p***@example.org");
        verify(otp).reissueDeliveryCode(delivery);
        verify(notifications).onRecipientChanged(eq(tenant), eq(deliveryId), any(), eq(need), any(), eq("654321"));
    }

    @Test
    @DisplayName("after the pickup the fee must be accepted first; once accepted it is journaled as due")
    void afterPickupCostsAndMustBeAccepted() {
        delivery.readThrough(DeliveryStatus.IN_TRANSIT, UUID.randomUUID(), null, null, null, null, null,
                java.time.Instant.now(), null);

        assertThatThrownBy(() -> service.change(tenant, needId, owner, typed(), null, false).block())
                .isInstanceOf(CodedStatusException.class)
                .extracting(e -> ((CodedStatusException) e).getCode()).isEqualTo(RecipientChangeService.SUPPLEMENT_NOT_ACCEPTED);
        verify(needs, never()).save(any());
        verify(journal, never()).record(any());
        assertThat(service.quote(tenant, needId, owner).block().feeAmount()).isEqualByComparingTo("750");

        var result = service.change(tenant, needId, owner, typed(), null, true).block();

        assertThat(result.phase()).isEqualTo(RecipientChange.AFTER_PICKUP);
        assertThat(result.feeAmount()).isEqualByComparingTo("750");
        assertThat(result.feeStatus()).isEqualTo("DUE");
        verify(otp).reissueDeliveryCode(delivery);
    }

    @Test
    @DisplayName("only the owner; a delivered parcel is closed; an identical recipient changes nothing")
    void refusals() {
        assertThatThrownBy(() -> service.change(tenant, needId, UUID.randomUUID(), typed(), null, true).block())
                .isInstanceOf(AccessDeniedException.class);

        when(designations.designate(eq(owner), any())).thenReturn(Mono.just(new RecipientDesignationService.Designation(
                RecipientMode.EXTERNAL, null, "Awa", null, "awa@example.org", null, null, null)));
        assertThatThrownBy(() -> service.change(tenant, needId, owner, typed(), null, true).block())
                .isInstanceOf(CodedStatusException.class)
                .extracting(e -> ((CodedStatusException) e).getCode()).isEqualTo(RecipientChangeService.NOTHING_CHANGED);

        delivery.readThrough(DeliveryStatus.DELIVERED, UUID.randomUUID(), null, null, null, null, null,
                java.time.Instant.now(), java.time.Instant.now());
        assertThatThrownBy(() -> service.change(tenant, needId, owner, typed(), null, true).block())
                .isInstanceOf(CodedStatusException.class)
                .extracting(e -> ((CodedStatusException) e).getCode()).isEqualTo(RecipientChangeService.PARCEL_CLOSED);
    }

    @Test
    @DisplayName("no courier yet: the change is free and no code is re-issued")
    void noDeliveryYet() {
        when(deliveries.findByDeliveryNeedId(needId)).thenReturn(Mono.empty());

        var result = service.change(tenant, needId, owner, typed(), null, false).block();

        assertThat(result.phase()).isEqualTo(RecipientChange.BEFORE_PICKUP);
        verify(otp, never()).reissueDeliveryCode(any());
        verify(notifications, never()).onRecipientChanged(any(), any(), any(), any(), any(), any());
    }
}
