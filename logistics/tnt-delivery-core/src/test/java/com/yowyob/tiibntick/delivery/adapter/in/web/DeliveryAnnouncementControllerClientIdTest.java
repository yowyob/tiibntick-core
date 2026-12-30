package com.yowyob.tiibntick.delivery.adapter.in.web;

import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.delivery.adapter.in.web.DeliveryAnnouncementController;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * X-Client-Id is also the header a platform backend uses to say which platform calls ("mobile-prod-a6eee636"): reading it
 * as the announcement's client UUID made {@code select} answer 400 "Invalid UUID string" for every platform call.
 */
@DisplayName("DeliveryAnnouncementController.resolveClientId")
class DeliveryAnnouncementControllerClientIdTest {

    private static UUID resolve(String header, TntUserIdentity caller) {
        return DeliveryAnnouncementController.resolveClientId(header, caller);
    }

    private static TntUserIdentity user(UUID id) {
        TntUserIdentity u = Mockito.mock(TntUserIdentity.class);
        Mockito.when(u.userId()).thenReturn(id);
        return u;
    }

    @Test
    @DisplayName("a platform client id in X-Client-Id is ignored: the client is the authenticated user")
    void platformClientIdFallsBackToTheCaller() {
        UUID me = UUID.randomUUID();
        assertThat(resolve("mobile-prod-a6eee636", user(me))).isEqualTo(me);
    }

    @Test
    @DisplayName("without the header, the client is the authenticated user")
    void noHeaderUsesTheCaller() {
        UUID me = UUID.randomUUID();
        assertThat(resolve(null, user(me))).isEqualTo(me);
    }

    @Test
    @DisplayName("audit F1: a UUID in X-Client-Id never lets an authenticated user act as another client")
    void uuidHeaderCannotOverrideTheAuthenticatedUser() {
        UUID me = UUID.randomUUID();
        assertThat(resolve(UUID.randomUUID().toString(), user(me))).isEqualTo(me);
    }

    @Test
    @DisplayName("a platform backend that carries no user still names the client with a UUID in X-Client-Id")
    void uuidHeaderIsHonouredWithoutAUser() {
        UUID header = UUID.randomUUID();
        assertThat(resolve(header.toString(), null)).isEqualTo(header);
    }

    @Test
    @DisplayName("neither a UUID header nor a user → 400 with an explicit message")
    void nothingToIdentifyTheClientIs400() {
        assertThatThrownBy(() -> resolve("mobile-prod-a6eee636", null))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }
}
