package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RecipientMode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Who the elected courier may call on the last leg (D-315 Q8). The number of the recipient is not published with the
 * announcement: the courier reads it here, only once the parcel is out for delivery, and never in a surprise, where
 * the person to call is the sender. Elected courier only.
 */
@Service
@RequiredArgsConstructor
public class RecipientContactService {

    public static final String NOT_LAST_LEG = "NOT_LAST_LEG";
    public static final String NO_PHONE = "NO_PHONE";

    private final ParcelParties parties;
    private final GofpUserRepository users;

    /** @param who {@code RECIPIENT} or {@code SENDER} (SELF, surprise and no-contact modes: the sender receives or knows) */
    public record Contact(String who, String name, String phone) { }

    public Mono<Contact> lastLegContact(UUID anyParcelId, UUID callerUserId) {
        return parties.ofAnyId(anyParcelId).flatMap(ctx -> {
            if (callerUserId == null || !callerUserId.equals(ctx.courierUserId())) {
                return Mono.<Contact>error(new AccessDeniedException("Only the elected courier reads this contact"));
            }
            DeliveryStatus status = ctx.delivery().getStatus();
            if (status != DeliveryStatus.OUT_FOR_DELIVERY && status != DeliveryStatus.DELIVERY_ATTEMPT_FAILED) {
                return Mono.<Contact>error(new CodedStatusException(HttpStatus.CONFLICT, NOT_LAST_LEG,
                        "Le contact du destinataire n'est donné qu'au dernier tronçon"));
            }
            DeliveryNeed need = ctx.need();
            RecipientMode mode = need.mode();
            if (mode == RecipientMode.ACCOUNT || mode == RecipientMode.EXTERNAL) {
                return parties.recipientAccountOf(need).map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty())
                        .flatMap(account -> account.isPresent()
                                ? users.findByCoreUserId(account.get()).map(u -> new Contact("RECIPIENT", name(need), u.getPhone()))
                                .defaultIfEmpty(new Contact("RECIPIENT", name(need), need.getRecipientPhone()))
                                : Mono.just(new Contact("RECIPIENT", name(need), need.getRecipientPhone())))
                        .flatMap(RecipientContactService::present);
            }
            // the sender receives it, knows the recipient, or wants the surprise kept: the sender is the person to call
            return users.findByCoreUserId(need.getUserId())
                    .map(u -> new Contact("SENDER", name(need.getSenderFirstName(), need.getSenderLastName(),
                            u.getFirstName(), u.getLastName()), need.getSenderPhone() != null && !need.getSenderPhone().isBlank()
                            ? need.getSenderPhone() : u.getPhone()))
                    .defaultIfEmpty(new Contact("SENDER", name(need.getSenderFirstName(), need.getSenderLastName(), null, null),
                            need.getSenderPhone()))
                    .flatMap(RecipientContactService::present);
        });
    }

    private static Mono<Contact> present(Contact c) {
        return c.phone() == null || c.phone().isBlank()
                ? Mono.<Contact>error(new CodedStatusException(HttpStatus.NOT_FOUND, NO_PHONE,
                        "Aucun numéro n'est connu : écrivez par la messagerie du colis"))
                : Mono.just(c);
    }

    private static String name(DeliveryNeed need) {
        return AnnouncementViews.joinName(need.getRecipientFirstName(), need.getRecipientLastName());
    }

    private static String name(String typedFirst, String typedLast, String accountFirst, String accountLast) {
        String typed = AnnouncementViews.joinName(typedFirst, typedLast);
        return typed.isEmpty() ? AnnouncementViews.joinName(accountFirst, accountLast) : typed;
    }
}
