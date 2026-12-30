package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.application.port.in.IAccountEligibility;
import com.yowyob.tiibntick.core.auth.application.port.in.IdentityGuard;
import com.yowyob.tiibntick.core.auth.domain.model.IdentityScope;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.service.ParcelCodeService;
import com.yowyob.tiibntick.core.gofreelancer.application.service.ParcelCodeService.CodeKind;
import com.yowyob.tiibntick.core.gofreelancer.application.service.ParcelCodeService.Target;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

/**
 * Sending a handover code from one account to another inside the parcel chat (D-270). The conversation itself is the
 * common chat (context {@code PARCEL}, the delivery id); these routes only send, forward and reveal the {@code CODE}
 * messages, so that the code is never typed in a message and never shown by a listing. Revealing is never cached.
 * Counters that send deposit or exit codes are subject to the verified-identity switch of the relay operations.
 */
@RestController
@RequestMapping("/api/v1/parcel-codes")
@RequiredArgsConstructor
public class ParcelCodeController {

    public record SendRequest(CodeKind kind, UUID toUserId, UUID toRelayPointId, UUID fromRelayPointId,
                              boolean remoteAcknowledged) { }

    public record ForwardRequest(UUID toUserId, UUID toRelayPointId, boolean remoteAcknowledged) { }

    private final ParcelCodeService codes;
    private final com.yowyob.tiibntick.core.gofreelancer.application.service.CourierSearchService courierSearch;

    private IAccountEligibility eligibility;

    @Autowired(required = false)
    public void setEligibility(IAccountEligibility eligibility) {
        this.eligibility = eligibility;
    }

    /** The delivery id to use as chat context and the people the caller can talk to about this parcel. */
    @GetMapping("/{parcelId}/parties")
    public Mono<ResponseEntity<ParcelCodeService.PartiesView>> parties(@PathVariable UUID parcelId,
                                                                      @CurrentUser(required = false) TntSecurityContext ctx) {
        return caller(ctx).flatMap(c -> codes.partiesFor(parcelId, c))
                .map(v -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(v));
    }

    /** The counter looks for the courier who comes next, to send them the exit code (D-344). */
    @GetMapping("/couriers/search")
    public Mono<ResponseEntity<java.util.List<com.yowyob.tiibntick.core.gofreelancer.application.port.out.CourierSearchStore.Found>>> searchCouriers(
            @org.springframework.web.bind.annotation.RequestParam UUID relayPointId,
            @org.springframework.web.bind.annotation.RequestParam String q,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return caller(ctx).thenMany(courierSearch.search(relayPointId, ctx, q)).collectList()
                .map(l -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(l));
    }

    @PostMapping("/{parcelId}/send")
    public Mono<ParcelCodeService.Sent> send(@PathVariable UUID parcelId, @Valid @RequestBody SendRequest body,
                                             @CurrentUser(required = false) TntSecurityContext ctx) {
        if (body == null || body.kind() == null) {
            return Mono.error(new IllegalArgumentException("kind is required"));
        }
        boolean counter = body.kind() == CodeKind.DEPOSIT || body.kind() == CodeKind.EXIT;
        Mono<Void> identity = counter ? IdentityGuard.require(eligibility, ctx, IdentityScope.RELAY_OPS) : Mono.empty();
        return identity.then(caller(ctx)).flatMap(c -> codes.send(parcelId, c, ctx, body.kind(),
                new Target(body.toUserId(), body.toRelayPointId()), body.fromRelayPointId(), body.remoteAcknowledged()));
    }

    @PostMapping("/messages/{messageId}/forward")
    public Mono<ParcelCodeService.Sent> forward(@PathVariable UUID messageId, @Valid @RequestBody ForwardRequest body,
                                                @CurrentUser(required = false) TntSecurityContext ctx) {
        return caller(ctx).flatMap(c -> codes.forward(messageId, c,
                new Target(body.toUserId(), body.toRelayPointId()), body.remoteAcknowledged()));
    }

    @GetMapping("/messages/{messageId}")
    public Mono<ResponseEntity<ParcelCodeService.Revealed>> reveal(@PathVariable UUID messageId,
                                                                  @CurrentUser(required = false) TntSecurityContext ctx) {
        return caller(ctx).flatMap(c -> codes.reveal(messageId, c))
                .map(v -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(v));
    }

    private static Mono<UUID> caller(TntSecurityContext ctx) {
        if (ctx == null || ctx.userId() == null) {
            return Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required"));
        }
        return Mono.just(ctx.userId());
    }
}
