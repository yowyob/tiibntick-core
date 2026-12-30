package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RecipientContactService;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RecipientNotificationService;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RecipientSearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * The sender's side of the recipient (D-314): finding the TiiBnTick account to send to, and asking for the delivery
 * code to be sent again to a recipient who holds it (the owner never reads it).
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ParcelRecipientController {

    private final RecipientSearchService search;
    private final RecipientNotificationService notifications;
    private final RecipientContactService contacts;

    /** Exact e-mail or phone → the account's id and a short name; never anything else about the person. */
    @GetMapping("/parcel-recipients/search")
    public Mono<ResponseEntity<RecipientSearchService.Match>> search(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String phone,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return search.search(ctx != null ? ctx.userId() : null, email, phone)
                .map(match -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(match));
    }

    /** The owner asks for the delivery code to be sent again to its recipient (account chat, or e-mail and SMS). */
    @PostMapping("/parcel-codes/{id}/resend-delivery")
    public Mono<ResponseEntity<Void>> resend(@PathVariable UUID id,
                                             @CurrentUser(required = false) TntSecurityContext ctx) {
        return notifications.resendDeliveryCode(id, ctx != null ? ctx.userId() : null)
                .thenReturn(ResponseEntity.accepted().<Void>build());
    }

    /** The number the elected courier may call, on the last leg only (D-315 Q8). */
    @GetMapping("/parcel-codes/{id}/last-leg-contact")
    public Mono<ResponseEntity<RecipientContactService.Contact>> lastLegContact(
            @PathVariable UUID id, @CurrentUser(required = false) TntSecurityContext ctx) {
        return contacts.lastLegContact(id, ctx != null ? ctx.userId() : null)
                .map(c -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(c));
    }
}
