package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RecipientMode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("How the sender designates the recipient (D-314, D-315)")
class RecipientDesignationServiceTest {

    private final UUID owner = UUID.randomUUID();
    private final UUID friend = UUID.randomUUID();
    private final GofpUserRepository users = mock(GofpUserRepository.class);
    private final RecipientDesignationService service = new RecipientDesignationService(users);

    private RecipientDesignationService.Typed typed(String mode, UUID account, String email, String phone) {
        return new RecipientDesignationService.Typed(mode, account, " Awa ", "Mballa", email, phone, null, null);
    }

    private String refusedWith(RecipientDesignationService.Typed t) {
        try {
            service.designate(owner, t).block();
            return null;
        } catch (CodedStatusException e) {
            return e.getCode();
        }
    }

    @Test
    @DisplayName("no mode: the contacts stay as typed, a bad e-mail is dropped quietly (older behaviour)")
    void noModeKeepsTheOldWay() {
        var d = service.designate(owner, typed(null, null, "not-an-email", " 699123456 ")).block();
        assertThat(d.mode()).isNull();
        assertThat(d.email()).isNull();
        assertThat(d.phone()).isEqualTo("699123456");
        assertThat(d.firstName()).isEqualTo("Awa");
    }

    @Test
    @DisplayName("ACCOUNT needs an existing account other than the sender")
    void accountMode() {
        when(users.findByCoreUserId(org.mockito.ArgumentMatchers.any())).thenReturn(Mono.empty());
        when(users.findByCoreUserId(friend)).thenReturn(Mono.just(GofpUser.builder().coreUserId(friend)
                .firstName("Marie").lastName("Dupont").build()));
        var d = service.designate(owner, new RecipientDesignationService.Typed("account", friend, null, null, "x@y.org",
                "699123456", null, null)).block();
        assertThat(d.mode()).isEqualTo(RecipientMode.ACCOUNT);
        assertThat(d.accountUserId()).isEqualTo(friend);
        assertThat(d.firstName()).isEqualTo("Marie");
        assertThat(d.email()).as("the account's contacts are never copied nor kept from the form").isNull();
        assertThat(d.phone()).isNull();

        assertThat(refusedWith(typed("ACCOUNT", null, null, null))).isEqualTo(RecipientDesignationService.ACCOUNT_REQUIRED);
        assertThat(refusedWith(typed("ACCOUNT", owner, null, null))).isEqualTo(RecipientDesignationService.IS_SENDER);
        assertThat(refusedWith(typed("ACCOUNT", UUID.randomUUID(), null, null))).isEqualTo(RecipientDesignationService.ACCOUNT_UNKNOWN);
    }

    @Test
    @DisplayName("EXTERNAL needs at least one valid contact, and refuses a contact that is not valid")
    void externalMode() {
        assertThat(service.designate(owner, typed("EXTERNAL", null, "awa@example.org", null)).block().email())
                .isEqualTo("awa@example.org");
        assertThat(service.designate(owner, typed("EXTERNAL", null, null, "+237699123456")).block().phone())
                .isEqualTo("+237699123456");
        assertThat(refusedWith(typed("EXTERNAL", null, null, null))).isEqualTo(RecipientDesignationService.CONTACT_REQUIRED);
        assertThat(refusedWith(typed("EXTERNAL", null, "bad", "699123456"))).isEqualTo(RecipientDesignationService.CONTACT_INVALID);
        assertThat(refusedWith(typed("EXTERNAL", null, "awa@example.org", "12"))).isEqualTo(RecipientDesignationService.CONTACT_INVALID);
    }

    @Test
    @DisplayName("SELF, NO_CONTACT and SURPRISE_SILENT keep no contact at all")
    void senderHeldModesKeepNoContact() {
        for (String mode : new String[] {"SELF", "NO_CONTACT", "SURPRISE_SILENT"}) {
            var d = service.designate(owner, typed(mode, null, "awa@example.org", "699123456")).block();
            assertThat(d.email()).as(mode).isNull();
            assertThat(d.phone()).as(mode).isNull();
            assertThat(d.accountUserId()).as(mode).isNull();
        }
    }

    @Test
    @DisplayName("SURPRISE_DISCREET keeps the contacts, a future reveal date and a gift message of 500 characters at most")
    void discreetSurprise() {
        Instant reveal = Instant.now().plus(2, ChronoUnit.DAYS);
        var d = service.designate(owner, new RecipientDesignationService.Typed("surprise_discreet", null, "Awa", "M",
                "awa@example.org", null, reveal, "  Joyeux anniversaire  ")).block();
        assertThat(d.mode()).isEqualTo(RecipientMode.SURPRISE_DISCREET);
        assertThat(d.revealAt()).isEqualTo(reveal);
        assertThat(d.giftMessage()).isEqualTo("Joyeux anniversaire");
        assertThat(d.email()).isEqualTo("awa@example.org");

        assertThat(refusedWith(new RecipientDesignationService.Typed("SURPRISE_DISCREET", null, null, null, null, null,
                Instant.now().minusSeconds(5), null))).isEqualTo(RecipientDesignationService.REVEAL_IN_THE_PAST);
        assertThat(refusedWith(new RecipientDesignationService.Typed("SURPRISE_DISCREET", null, null, null, null, null,
                null, "x".repeat(501)))).isEqualTo(RecipientDesignationService.GIFT_MESSAGE_TOO_LONG);
    }

    @Test
    @DisplayName("an unknown mode is refused")
    void unknownMode() {
        assertThat(refusedWith(typed("TELEPATHY", null, null, null))).isEqualTo(RecipientDesignationService.MODE_UNKNOWN);
    }

    @Test
    @DisplayName("without a stored mode, the need reads its mode from the typed contacts")
    void derivedMode() {
        assertThat(RecipientMode.derived("a@b.org", null)).isEqualTo(RecipientMode.EXTERNAL);
        assertThat(RecipientMode.derived(null, "699123456")).isEqualTo(RecipientMode.EXTERNAL);
        assertThat(RecipientMode.derived(" ", null)).isEqualTo(RecipientMode.NO_CONTACT);
    }
}
