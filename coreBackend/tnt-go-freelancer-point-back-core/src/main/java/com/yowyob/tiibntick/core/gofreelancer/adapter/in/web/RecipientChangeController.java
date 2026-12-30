package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RecipientChangeService;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RecipientDesignationService;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RecipientChange;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * The sender changes who receives the parcel (D-315 Q7): the price of doing it now, the change itself, the journal.
 * Owner only. After the pickup the change costs a fee that must be accepted in the request.
 */
@RestController
@RequestMapping("/api/delivery-needs/{needId}")
@RequiredArgsConstructor
public class RecipientChangeController {

    /** What the sender types; {@code acceptSupplement} confirms the fee when the parcel is already on its way. */
    public record ChangeRequest(@Size(max = TntInputLimits.SHORT_TEXT) String recipientMode, UUID recipientUserId, @Size(max = TntInputLimits.SHORT_TEXT) String recipientFirstName,
                                @Size(max = TntInputLimits.SHORT_TEXT) String recipientLastName, @Size(max = TntInputLimits.MEDIUM_TEXT) String recipientEmail, @Size(max = TntInputLimits.SHORT_TEXT) String recipientPhone,
                                Instant revealAt, @Size(max = TntInputLimits.LONG_TEXT) String giftMessage, @Size(max = TntInputLimits.SHORT_TEXT) String recipientLanguage,
                                boolean acceptSupplement) { }

    private final RecipientChangeService service;

    @GetMapping("/recipient-change/quote")
    public Mono<ResponseEntity<RecipientChangeService.Quote>> quote(@PathVariable UUID needId,
                                                                    @CurrentUser(required = false) TntSecurityContext ctx) {
        UUID user = user(ctx);
        return service.quote(ctx.tenantId(), needId, user)
                .map(q -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(q));
    }

    @PatchMapping("/recipient")
    public Mono<ResponseEntity<RecipientChangeService.Result>> change(@PathVariable UUID needId,
                                                                      @Valid @RequestBody ChangeRequest body,
                                                                      @CurrentUser(required = false) TntSecurityContext ctx) {
        UUID user = user(ctx);
        var typed = new RecipientDesignationService.Typed(body.recipientMode(), body.recipientUserId(),
                body.recipientFirstName(), body.recipientLastName(), body.recipientEmail(), body.recipientPhone(),
                body.revealAt(), body.giftMessage());
        return service.change(ctx.tenantId(), needId, user, typed, body.recipientLanguage(), body.acceptSupplement())
                .map(r -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(r));
    }

    @GetMapping("/recipient-changes")
    public Mono<ResponseEntity<List<RecipientChange>>> history(@PathVariable UUID needId,
                                                              @CurrentUser(required = false) TntSecurityContext ctx) {
        UUID user = user(ctx);
        return service.history(needId, user).collectList()
                .map(l -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(l));
    }

    private static UUID user(TntSecurityContext ctx) {
        if (ctx == null || ctx.userId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return ctx.userId();
    }
}
