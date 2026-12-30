package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RecipientMode;
import com.yowyob.tiibntick.core.gofreelancer.domain.policy.RecipientContacts;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/**
 * Turns what the sender typed about the recipient into a valid designation (D-314): one mode, and only the fields
 * that mode keeps. A request without a mode stays what it always was (contacts kept as typed, a bad e-mail dropped
 * quietly); a request with a mode is strict, so the sender is told at once what is missing.
 */
@Service
@RequiredArgsConstructor
public class RecipientDesignationService {

    public static final String MODE_UNKNOWN = "RECIPIENT_MODE_UNKNOWN";
    public static final String ACCOUNT_REQUIRED = "RECIPIENT_ACCOUNT_REQUIRED";
    public static final String ACCOUNT_UNKNOWN = "RECIPIENT_ACCOUNT_UNKNOWN";
    public static final String IS_SENDER = "RECIPIENT_IS_SENDER";
    public static final String CONTACT_REQUIRED = "RECIPIENT_CONTACT_REQUIRED";
    public static final String CONTACT_INVALID = "RECIPIENT_CONTACT_INVALID";
    public static final String REVEAL_IN_THE_PAST = "REVEAL_AT_IN_THE_PAST";
    public static final String GIFT_MESSAGE_TOO_LONG = "GIFT_MESSAGE_TOO_LONG";

    public static final int GIFT_MESSAGE_MAX = 500;

    /** What the sender typed. */
    public record Typed(String mode, UUID accountUserId, String firstName, String lastName, String email, String phone,
                        Instant revealAt, String giftMessage) { }

    /** What the need keeps. */
    public record Designation(RecipientMode mode, UUID accountUserId, String firstName, String lastName, String email,
                              String phone, Instant revealAt, String giftMessage) { }

    private final GofpUserRepository users;

    public Mono<Designation> designate(UUID ownerUserId, Typed typed) {
        String email = RecipientContacts.email(typed.email());
        String phone = RecipientContacts.phone(typed.phone());
        String first = clean(typed.firstName());
        String last = clean(typed.lastName());
        if (typed.mode() == null || typed.mode().isBlank()) {
            return Mono.just(new Designation(null, null, first, last, email, clean(typed.phone()), null, null));
        }
        RecipientMode mode;
        try {
            mode = RecipientMode.valueOf(typed.mode().strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Mono.error(refusal(MODE_UNKNOWN, "Mode de destinataire inconnu : " + typed.mode()));
        }
        boolean emailTyped = typed.email() != null && !typed.email().isBlank();
        boolean phoneTyped = typed.phone() != null && !typed.phone().isBlank();
        if ((emailTyped && email == null) || (phoneTyped && phone == null)) {
            return Mono.error(refusal(CONTACT_INVALID, emailTyped && email == null
                    ? "L'adresse e-mail du destinataire n'est pas valide"
                    : "Le numéro de téléphone du destinataire n'est pas valide"));
        }
        return switch (mode) {
            case SELF, NO_CONTACT, SURPRISE_SILENT -> Mono.just(new Designation(mode, null, first, last, null, null, null, null));
            case EXTERNAL -> email == null && phone == null
                    ? Mono.error(refusal(CONTACT_REQUIRED, "Indiquez au moins une adresse e-mail ou un numéro de téléphone du destinataire, ou choisissez un autre mode"))
                    : Mono.just(new Designation(mode, null, first, last, email, phone, null, null));
            case SURPRISE_DISCREET -> surprise(first, last, email, phone, typed);
            case ACCOUNT -> account(ownerUserId, typed, first, last);
        };
    }

    private Mono<Designation> surprise(String first, String last, String email, String phone, Typed typed) {
        if (typed.revealAt() != null && !typed.revealAt().isAfter(Instant.now())) {
            return Mono.error(refusal(REVEAL_IN_THE_PAST, "La date de révélation doit être dans le futur"));
        }
        String gift = typed.giftMessage() == null || typed.giftMessage().isBlank() ? null : typed.giftMessage().strip();
        if (gift != null && gift.length() > GIFT_MESSAGE_MAX) {
            return Mono.error(refusal(GIFT_MESSAGE_TOO_LONG, "Le message cadeau dépasse " + GIFT_MESSAGE_MAX + " caractères"));
        }
        return Mono.just(new Designation(RecipientMode.SURPRISE_DISCREET, null, first, last, email, phone,
                typed.revealAt(), gift));
    }

    private Mono<Designation> account(UUID ownerUserId, Typed typed, String first, String last) {
        UUID id = typed.accountUserId();
        if (id == null) {
            return Mono.error(refusal(ACCOUNT_REQUIRED, "Choisissez le compte TiiBnTick du destinataire"));
        }
        if (id.equals(ownerUserId)) {
            return Mono.error(refusal(IS_SENDER, "Le destinataire est vous-même : choisissez « Moi-même »"));
        }
        return users.findByCoreUserId(id)
                .switchIfEmpty(Mono.error(() -> refusal(ACCOUNT_UNKNOWN, "Ce compte TiiBnTick n'existe pas")))
                .map(u -> new Designation(RecipientMode.ACCOUNT, id,
                        first != null ? first : clean(u.getFirstName()), last != null ? last : clean(u.getLastName()),
                        null, null, null, null));
    }

    private static String clean(String raw) {
        if (raw == null) {
            return null;
        }
        String v = raw.strip();
        return v.isEmpty() ? null : v.substring(0, Math.min(v.length(), 120));
    }

    private static CodedStatusException refusal(String code, String reason) {
        return new CodedStatusException(HttpStatus.BAD_REQUEST, code, reason);
    }
}
