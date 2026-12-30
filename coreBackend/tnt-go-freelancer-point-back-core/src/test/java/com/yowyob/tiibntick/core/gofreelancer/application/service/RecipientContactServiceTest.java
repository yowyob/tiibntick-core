package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RecipientMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Who the elected courier may call on the last leg (D-315 Q8)")
class RecipientContactServiceTest {

    private final UUID owner = UUID.randomUUID(), courier = UUID.randomUUID(), account = UUID.randomUUID(),
            parcel = UUID.randomUUID();
    private final ParcelParties parties = mock(ParcelParties.class);
    private final GofpUserRepository users = mock(GofpUserRepository.class);
    private final RecipientContactService service = new RecipientContactService(parties, users);
    private Delivery delivery;

    @BeforeEach
    void setUp() {
        delivery = new Delivery();
        delivery.setId(UUID.randomUUID());
        delivery.readThrough(DeliveryStatus.OUT_FOR_DELIVERY, courier, null, null, null, null, null, null, null);
        when(users.findByCoreUserId(owner)).thenReturn(Mono.just(GofpUser.builder().coreUserId(owner)
                .firstName("Paul").lastName("Typed").phone("+237600000001").build()));
        when(users.findByCoreUserId(account)).thenReturn(Mono.just(GofpUser.builder().coreUserId(account)
                .firstName("Marie").phone("+237600000002").build()));
        when(parties.recipientAccountOf(any())).thenReturn(Mono.empty());
    }

    private void parcel(DeliveryNeed need) {
        when(parties.ofAnyId(parcel)).thenReturn(Mono.just(new ParcelParties.Context(delivery, need, owner, courier, null,
                List.of())));
    }

    private DeliveryNeed need(RecipientMode mode, String phone) {
        return DeliveryNeed.builder().id(UUID.randomUUID()).userId(owner).recipientMode(mode).recipientFirstName("Awa")
                .recipientPhone(phone).build();
    }

    @Test
    @DisplayName("a recipient reached by a typed number: the courier calls them; with an account, the account's number")
    void recipient() {
        parcel(need(RecipientMode.EXTERNAL, "+237699999999"));
        var c = service.lastLegContact(parcel, courier).block();
        assertThat(c.who()).isEqualTo("RECIPIENT");
        assertThat(c.phone()).isEqualTo("+237699999999");

        DeliveryNeed accountNeed = need(RecipientMode.ACCOUNT, null);
        parcel(accountNeed);
        when(parties.recipientAccountOf(accountNeed)).thenReturn(Mono.just(account));
        assertThat(service.lastLegContact(parcel, courier).block().phone()).isEqualTo("+237600000002");
    }

    @Test
    @DisplayName("SELF, surprises and no-contact: the person to call is the sender")
    void sender() {
        for (RecipientMode mode : List.of(RecipientMode.SELF, RecipientMode.NO_CONTACT, RecipientMode.SURPRISE_DISCREET,
                RecipientMode.SURPRISE_SILENT)) {
            parcel(need(mode, "+237699999999"));
            var c = service.lastLegContact(parcel, courier).block();
            assertThat(c.who()).as(mode.name()).isEqualTo("SENDER");
            assertThat(c.phone()).as(mode.name()).isEqualTo("+237600000001");
        }
    }

    @Test
    @DisplayName("only the elected courier, only on the last leg, and a missing number is said")
    void refusals() {
        parcel(need(RecipientMode.EXTERNAL, "+237699999999"));
        assertThatThrownBy(() -> service.lastLegContact(parcel, UUID.randomUUID()).block()).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.lastLegContact(parcel, owner).block()).isInstanceOf(AccessDeniedException.class);

        delivery.readThrough(DeliveryStatus.IN_TRANSIT, courier, null, null, null, null, null, null, null);
        assertThatThrownBy(() -> service.lastLegContact(parcel, courier).block()).isInstanceOf(CodedStatusException.class)
                .extracting(e -> ((CodedStatusException) e).getCode()).isEqualTo(RecipientContactService.NOT_LAST_LEG);

        delivery.readThrough(DeliveryStatus.OUT_FOR_DELIVERY, courier, null, null, null, null, null, null, null);
        parcel(need(RecipientMode.EXTERNAL, null));
        assertThatThrownBy(() -> service.lastLegContact(parcel, courier).block()).isInstanceOf(CodedStatusException.class)
                .extracting(e -> ((CodedStatusException) e).getCode()).isEqualTo(RecipientContactService.NO_PHONE);
    }
}
