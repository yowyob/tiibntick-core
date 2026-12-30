package com.yowyob.tiibntick.core.notify.infrastructure.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("What a person is told when their standing or identity changes (LA-3)")
class UserAccountMessagesTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final UUID USER = UUID.randomUUID();
    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID ADMIN = UUID.randomUUID();

    private static JsonNode standing(String from, String to, String reason, String until) throws Exception {
        return MAPPER.readTree("""
                {"eventId":"%s","userId":"%s","tenantId":"%s","from":"%s","to":"%s","reason":%s,"until":%s,
                 "immediate":true,"decidedBy":"%s","occurredAt":1766000000.5}
                """.formatted(UUID.randomUUID(), USER, TENANT, from, to,
                reason == null ? "null" : "\"" + reason + "\"", until == null ? "null" : until, ADMIN));
    }

    private static JsonNode identity(String from, String to) throws Exception {
        return MAPPER.readTree("""
                {"eventId":"%s","userId":"%s","tenantId":"%s","from":"%s","to":"%s","reviewedBy":"%s","occurredAt":1766000000.5}
                """.formatted(UUID.randomUUID(), USER, TENANT, from, to, ADMIN));
    }

    private static UserNotification only(Optional<UserNotification> n) {
        assertThat(n).isPresent();
        return n.get();
    }

    @Test
    @DisplayName("a ban is critical, names the reason, goes to the person only, in the tenant of the event")
    void ban() throws Exception {
        UserNotification n = only(UserAccountMessages.standing(standing("ACTIVE", "BANNED", "Fraud", null), "default"));
        assertThat(n.templateKey()).isEqualTo(UserAccountMessages.BANNED);
        assertThat(n.kind()).isEqualTo(Kind.CRITICAL);
        assertThat(n.userId()).isEqualTo(USER);
        assertThat(n.tenantId()).isEqualTo(TENANT.toString());
        assertThat(n.params()).containsEntry("reason", "Fraud").doesNotContainKey("until");
    }

    @Test
    @DisplayName("a suspension with an end date (decimal seconds or ISO text) tells the end as a neutral date")
    void suspensionWithEnd() throws Exception {
        // 1767225600 = 2026-01-01T00:00:00Z
        UserNotification numeric = only(UserAccountMessages.standing(standing("ACTIVE", "SUSPENDED", "Late", "1767225600.0"), "d"));
        assertThat(numeric.templateKey()).isEqualTo(UserAccountMessages.SUSPENDED_UNTIL);
        assertThat(numeric.kind()).isEqualTo(Kind.CRITICAL);
        assertThat(numeric.params()).containsEntry("until", "2026-01-01").containsEntry("reason", "Late");
        UserNotification iso = only(UserAccountMessages.standing(standing("ACTIVE", "SUSPENDED", "Late", "\"2026-01-01T00:00:00Z\""), "d"));
        assertThat(iso.params()).containsEntry("until", "2026-01-01");
        UserNotification open = only(UserAccountMessages.standing(standing("ACTIVE", "SUSPENDED", "Late", null), "d"));
        assertThat(open.templateKey()).isEqualTo(UserAccountMessages.SUSPENDED);
    }

    @Test
    @DisplayName("a restriction is important, with or without an end")
    void restriction() throws Exception {
        UserNotification n = only(UserAccountMessages.standing(standing("ACTIVE", "RESTRICTED", "Check", null), "d"));
        assertThat(n.templateKey()).isEqualTo(UserAccountMessages.RESTRICTED);
        assertThat(n.kind()).isEqualTo(Kind.IMPORTANT);
        assertThat(only(UserAccountMessages.standing(standing("ACTIVE", "RESTRICTED", "Check", "1767225600"), "d")).templateKey())
                .isEqualTo(UserAccountMessages.RESTRICTED_UNTIL);
    }

    @Test
    @DisplayName("a lifting (by an administrator or by the end date) says the account is active again and never carries the internal note")
    void lifting() throws Exception {
        UserNotification n = only(UserAccountMessages.standing(standing("BANNED", "ACTIVE", "Appeal accepted, see ticket 42", null), "d"));
        assertThat(n.templateKey()).isEqualTo(UserAccountMessages.LIFTED);
        assertThat(n.kind()).isEqualTo(Kind.IMPORTANT);
        assertThat(n.params()).isEmpty();
    }

    @Test
    @DisplayName("nothing internal leaves the event: no administrator, no event id, no flag, only the reason and the end")
    void nothingInternalIsExposed() throws Exception {
        UserNotification n = only(UserAccountMessages.standing(standing("ACTIVE", "SUSPENDED", "Late", "1767225600"), "d"));
        assertThat(n.params().keySet()).containsExactlyInAnyOrder("reason", "until");
        assertThat(n.params().toString()).doesNotContain(ADMIN.toString());
        assertThat(n.metadata().toString()).doesNotContain(ADMIN.toString()).doesNotContain("Late");
        assertThat(n.contact().email()).isNull();
        assertThat(n.contact().phone()).isNull();
    }

    @Test
    @DisplayName("an unchanged or unknown standing says nothing; a missing reason never prints a blank; a very long one is cut")
    void edges() throws Exception {
        assertThat(UserAccountMessages.standing(standing("BANNED", "BANNED", "x", null), "d")).isEmpty();
        assertThat(UserAccountMessages.standing(standing("ACTIVE", "SOMETHING_NEW", "x", null), "d")).isEmpty();
        assertThat(only(UserAccountMessages.standing(standing("ACTIVE", "BANNED", null, null), "d")).params())
                .containsEntry("reason", "-");
        String longReason = "r".repeat(900);
        assertThat((String) only(UserAccountMessages.standing(standing("ACTIVE", "BANNED", longReason, null), "d"))
                .params().get("reason")).hasSize(500);
    }

    @Test
    @DisplayName("a tenant-less event uses the default tenant; an event with no valid person is refused loudly")
    void tenantAndPerson() throws Exception {
        JsonNode noTenant = MAPPER.readTree("{\"userId\":\"" + USER + "\",\"from\":\"ACTIVE\",\"to\":\"BANNED\",\"reason\":\"x\"}");
        assertThat(only(UserAccountMessages.standing(noTenant, "default-tenant")).tenantId()).isEqualTo("default-tenant");
        JsonNode noUser = MAPPER.readTree("{\"userId\":\"nope\",\"from\":\"ACTIVE\",\"to\":\"BANNED\",\"reason\":\"x\"}");
        assertThatThrownBy(() -> UserAccountMessages.standing(noUser, "d")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("identity: verified is information, rejected asks for action, a step of the review says nothing")
    void identity() throws Exception {
        UserNotification ok = only(UserAccountMessages.identity(identity("UNDER_REVIEW", "VERIFIED"), "d"));
        assertThat(ok.templateKey()).isEqualTo(UserAccountMessages.IDENTITY_VERIFIED);
        assertThat(ok.kind()).isEqualTo(Kind.INFO);
        UserNotification ko = only(UserAccountMessages.identity(identity("UNDER_REVIEW", "REJECTED"), "d"));
        assertThat(ko.templateKey()).isEqualTo(UserAccountMessages.IDENTITY_REJECTED);
        assertThat(ko.kind()).isEqualTo(Kind.IMPORTANT);
        assertThat(ko.params()).isEmpty();
        assertThat(UserAccountMessages.identity(identity("PENDING", "UNDER_REVIEW"), "d")).isEmpty();
        assertThat(UserAccountMessages.identity(identity("VERIFIED", "VERIFIED"), "d")).isEmpty();
    }

    @Test
    @DisplayName("a suspension that ended by itself (no administrator) has its own wording; an administrator's lifting keeps the usual one")
    void suspensionEndedByItself() throws Exception {
        JsonNode auto = MAPPER.readTree("""
                {"eventId":"%s","userId":"%s","tenantId":"%s","from":"SUSPENDED","to":"ACTIVE","reason":"Suspension ended",
                 "until":null,"immediate":false,"decidedBy":null,"occurredAt":1766000000.5}
                """.formatted(UUID.randomUUID(), USER, TENANT));
        UserNotification n = only(UserAccountMessages.standing(auto, "d"));
        assertThat(n.templateKey()).isEqualTo(UserAccountMessages.SUSPENSION_ENDED);
        assertThat(n.kind()).isEqualTo(Kind.IMPORTANT);
        assertThat(n.params()).doesNotContainKey("reason");
        assertThat(only(UserAccountMessages.standing(standing("SUSPENDED", "ACTIVE", "Erreur", null), "d")).templateKey())
                .isEqualTo(UserAccountMessages.LIFTED);
    }

    @Test
    @DisplayName("an identity sent back to pending after a decision is told; a first submission is not")
    void identityBackToPending() throws Exception {
        UserNotification n = only(UserAccountMessages.identity(identity("VERIFIED", "PENDING"), "d"));
        assertThat(n.templateKey()).isEqualTo(UserAccountMessages.IDENTITY_RESET);
        assertThat(n.kind()).isEqualTo(Kind.IMPORTANT);
        assertThat(UserAccountMessages.identity(identity("REJECTED", "PENDING"), "d")).isPresent();
        assertThat(UserAccountMessages.identity(identity("UNDER_REVIEW", "PENDING"), "d")).isEmpty();
        assertThat(UserAccountMessages.identity(identity("PENDING", "UNDER_REVIEW"), "d")).isEmpty();
    }
}
