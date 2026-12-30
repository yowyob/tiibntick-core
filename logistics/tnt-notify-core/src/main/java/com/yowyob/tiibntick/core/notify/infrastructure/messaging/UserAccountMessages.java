package com.yowyob.tiibntick.core.notify.infrastructure.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Contact;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * What a person is told when their standing or their identity verification changes (LA-3, D-290). Pure: an event
 * goes in, the message to the person (or nothing) comes out.
 *
 * <p>Only the person concerned receives the reason typed by the administrator; who decided, the previous reviewer or
 * any other internal field never leaves the event. The text is a template key rendered in the person's language.
 */
final class UserAccountMessages {

    static final String APPLICATION = "tiibntick-account";

    static final String RESTRICTED = "notify.user.standing.restricted";
    static final String RESTRICTED_UNTIL = "notify.user.standing.restricted_until";
    static final String SUSPENDED = "notify.user.standing.suspended";
    static final String SUSPENDED_UNTIL = "notify.user.standing.suspended_until";
    static final String BANNED = "notify.user.standing.banned";
    static final String LIFTED = "notify.user.standing.lifted";
    static final String SUSPENSION_ENDED = "notify.user.standing.suspension_ended";
    static final String IDENTITY_RESET = "notify.user.identity.reset";
    static final String IDENTITY_VERIFIED = "notify.user.identity.verified";
    static final String IDENTITY_REJECTED = "notify.user.identity.rejected";

    /** The administrator's text is bounded on the way in (500); this is a second belt for a foreign producer. */
    private static final int MAX_REASON = 500;

    private UserAccountMessages() {
    }

    /** {@code defaultTenant} is used when the event names no tenant (a person first seen without one). */
    static Optional<UserNotification> standing(JsonNode event, String defaultTenant) {
        String to = text(event, "to");
        String from = text(event, "from");
        if (to == null || to.equals(from)) {
            return Optional.empty();
        }
        String until = date(instant(event.get("until")));
        Map<String, Object> params = new LinkedHashMap<>();
        String key;
        Kind kind;
        switch (to) {
            case "RESTRICTED" -> {
                key = until == null ? RESTRICTED : RESTRICTED_UNTIL;
                kind = Kind.IMPORTANT;
                params.put("reason", reason(event));
            }
            case "SUSPENDED" -> {
                key = until == null ? SUSPENDED : SUSPENDED_UNTIL;
                kind = Kind.CRITICAL;
                params.put("reason", reason(event));
            }
            case "BANNED" -> {
                key = BANNED;
                kind = Kind.CRITICAL;
                params.put("reason", reason(event));
                until = null;
            }
            case "ACTIVE" -> {
                // Lifting by an administrator: the lifting reason is an internal note, not sent. A suspension that simply
                // reached its end date (no administrator behind the change) has its own wording.
                key = "SUSPENDED".equals(from) && isNull(event, "decidedBy")
                        ? SUSPENSION_ENDED : LIFTED;
                kind = Kind.IMPORTANT;
                until = null;
            }
            default -> {
                return Optional.empty();
            }
        }
        if (until != null) {
            params.put("until", until);
        }
        return build(event, key, kind, params, Map.of("event", key, "status", to), defaultTenant);
    }

    static Optional<UserNotification> identity(JsonNode event, String defaultTenant) {
        String to = text(event, "to");
        String from = text(event, "from");
        if (to == null || to.equals(from)) {
            return Optional.empty();
        }
        return switch (to) {
            case "VERIFIED" -> build(event, IDENTITY_VERIFIED, Kind.INFO, Map.of(),
                    Map.of("event", IDENTITY_VERIFIED, "identity", to), defaultTenant);
            case "REJECTED" -> build(event, IDENTITY_REJECTED, Kind.IMPORTANT, Map.of(),
                    Map.of("event", IDENTITY_REJECTED, "identity", to), defaultTenant);
            // Back to pending after a decision (verified or refused): the person is told; a first PENDING / UNDER_REVIEW
            // is only a step of the review, not a decision.
            case "PENDING" -> "VERIFIED".equals(from) || "REJECTED".equals(from)
                    ? build(event, IDENTITY_RESET, Kind.IMPORTANT, Map.of(), Map.of("event", IDENTITY_RESET, "identity", to),
                            defaultTenant)
                    : Optional.empty();
            default -> Optional.empty();
        };
    }

    private static boolean isNull(JsonNode node, String field) {
        JsonNode v = node.get(field);
        return v == null || v.isNull();
    }

    private static Optional<UserNotification> build(JsonNode event, String key, Kind kind, Map<String, Object> params,
                                                    Map<String, String> metadata, String defaultTenant) {
        UUID user = uuid(event, "userId");
        if (user == null) {
            throw new IllegalArgumentException("Event without a valid userId: not a person event");
        }
        String tenant = text(event, "tenantId");
        return Optional.of(new UserNotification(tenant != null ? tenant : defaultTenant, null, user, APPLICATION, key,
                params, kind, Contact.NONE, metadata));
    }

    private static String reason(JsonNode event) {
        String reason = text(event, "reason");
        if (reason == null || reason.isBlank()) {
            return "-";
        }
        String clean = reason.strip();
        return clean.length() > MAX_REASON ? clean.substring(0, MAX_REASON) : clean;
    }

    static UUID uuid(JsonNode node, String field) {
        String value = text(node, field);
        try {
            return value == null ? null : UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() || value.asText().isBlank() ? null : value.asText();
    }

    /** An instant written as ISO text or, by the default Jackson settings, as decimal seconds. */
    static Instant instant(JsonNode value) {
        if (value == null || value.isNull()) {
            return null;
        }
        try {
            if (value.isNumber()) {
                long seconds = value.decimalValue().longValue();
                return Instant.ofEpochSecond(seconds);
            }
            return Instant.parse(value.asText());
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** A neutral ISO date (UTC): the same text reads right in French and in English. */
    private static String date(Instant at) {
        return at == null ? null : LocalDate.ofInstant(at, ZoneOffset.UTC).toString();
    }
}
