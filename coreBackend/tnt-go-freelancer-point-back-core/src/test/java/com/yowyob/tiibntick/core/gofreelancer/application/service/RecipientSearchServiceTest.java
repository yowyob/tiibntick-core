package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Finding the account to send a parcel to (D-314)")
class RecipientSearchServiceTest {

    private final UUID me = UUID.randomUUID();
    private final UUID marie = UUID.randomUUID();
    private final GofpUserRepository users = mock(GofpUserRepository.class);
    private final RecipientSearchService service = new RecipientSearchService(users);

    private void accounts() {
        when(users.findByEmailIgnoreCase(any())).thenReturn(Mono.empty());
        when(users.findByPhoneLast9(any())).thenReturn(Mono.empty());
        GofpUser marieRow = GofpUser.builder().coreUserId(marie).firstName("Marie").lastName("Dupont")
                .email("marie@example.org").phone("+237699123456").build();
        when(users.findByEmailIgnoreCase("marie@example.org")).thenReturn(Mono.just(marieRow));
        when(users.findByPhoneLast9("699123456")).thenReturn(Mono.just(marieRow));
        when(users.findByEmailIgnoreCase("me@example.org")).thenReturn(Mono.just(
                GofpUser.builder().coreUserId(me).firstName("Moi").lastName("Meme").build()));
    }

    @Test
    @DisplayName("an exact e-mail or any writing of the phone finds the account, and shows a short name only")
    void findsByEmailOrPhone() {
        accounts();
        var byMail = service.search(me, "marie@example.org", null).block();
        assertThat(byMail.found()).isTrue();
        assertThat(byMail.userId()).isEqualTo(marie);
        assertThat(byMail.displayName()).isEqualTo("Marie D.");
        assertThat(service.search(me, null, "00237 699 12 34 56").block().userId()).isEqualTo(marie);
    }

    @Test
    @DisplayName("nobody, or the caller himself: found is false, and the caller is told it is him")
    void nobodyOrYou() {
        accounts();
        assertThat(service.search(me, "ghost@example.org", null).block().found()).isFalse();
        var you = service.search(me, "me@example.org", null).block();
        assertThat(you.found()).isFalse();
        assertThat(you.you()).isTrue();
        assertThat(you.userId()).isNull();
    }

    @Test
    @DisplayName("a query without a valid e-mail or phone is refused; ten lookups a minute at most")
    void refusesAndLimits() {
        accounts();
        assertThatThrownBy(() -> service.search(me, "nope", "12").block()).isInstanceOf(CodedStatusException.class)
                .extracting(e -> ((CodedStatusException) e).getCode()).isEqualTo(RecipientSearchService.QUERY_REQUIRED);
        for (int i = 0; i < RecipientSearchService.PER_MINUTE; i++) {
            service.search(me, "marie@example.org", null).block();
        }
        assertThatThrownBy(() -> service.search(me, "marie@example.org", null).block())
                .isInstanceOf(CodedStatusException.class)
                .extracting(e -> ((CodedStatusException) e).getCode()).isEqualTo(RecipientSearchService.TOO_MANY);
        assertThat(service.search(UUID.randomUUID(), "marie@example.org", null).block().found()).as("another person is not limited").isTrue();
    }
}
