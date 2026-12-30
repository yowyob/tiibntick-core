package com.yowyob.tiibntick.core.gofreelancer.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryQueryUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointTeamRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IRelayStepCodeStore;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

@DisplayName("Parcel parties — the recipient's account is found by the e-mail kept on the need (LA-1ter, D-310)")
class ParcelPartiesRecipientTest {

    private final UUID deliveryId = UUID.randomUUID(), needId = UUID.randomUUID(), owner = UUID.randomUUID(),
            courier = UUID.randomUUID(), recipient = UUID.randomUUID();
    private final DeliveryRepository deliveries = mock(DeliveryRepository.class);
    private final IDeliveryNeedRepository needs = mock(IDeliveryNeedRepository.class);
    private final GofpUserRepository users = mock(GofpUserRepository.class);
    private final IRelayStepCodeStore stepCodes = mock(IRelayStepCodeStore.class);
    private final ParcelParties parties = new ParcelParties(deliveries, needs, mock(GofpFreelancerRepository.class), users,
            mock(GofpRelayPointRepository.class), mock(GofpRelayPointTeamRepository.class), stepCodes,
            mock(DeliveryQueryUseCase.class));

    private void parcel(String recipientEmail) {
        Delivery delivery = new Delivery();
        delivery.setId(deliveryId);
        delivery.setDeliveryNeedId(needId);
        delivery.setDriverUserId(courier);
        DeliveryNeed need = DeliveryNeed.builder().id(needId).userId(owner).recipientEmail(recipientEmail).build();
        when(deliveries.findById(deliveryId)).thenReturn(Mono.just(delivery));
        when(needs.findById(needId)).thenReturn(Mono.just(need));
        when(stepCodes.findOpen(any(), any())).thenReturn(Mono.empty());
    }

    @Test
    @DisplayName("an e-mail typed in another case is looked up without case and finds the account")
    void anotherCaseFindsTheAccount() {
        parcel("  Marie@Example.org ");
        when(users.findByEmailIgnoreCase("Marie@Example.org"))
                .thenReturn(Mono.just(GofpUser.builder().coreUserId(recipient).email("marie@example.org").build()));

        assertThat(parties.ofDelivery(deliveryId).block().recipientUserId()).isEqualTo(recipient);
    }

    @Test
    @DisplayName("no e-mail on the need, or no account for it: the parcel has no recipient account")
    void noEmailNoAccount() {
        parcel(null);
        assertThat(parties.ofDelivery(deliveryId).block().recipientUserId()).isNull();

        parcel("unknown@example.org");
        when(users.findByEmailIgnoreCase("unknown@example.org")).thenReturn(Mono.empty());
        assertThat(parties.ofDelivery(deliveryId).block().recipientUserId()).isNull();
    }
}
