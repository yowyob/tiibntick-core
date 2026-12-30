package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AddressDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.service.DestinationChangeService;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DestinationChangeRequest;
import lombok.RequiredArgsConstructor;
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

import java.util.List;
import java.util.UUID;

/**
 * Sending a parcel somewhere else once a courier is elected (D-342). The sender asks (price first, then the request,
 * then cancel if the courier has not answered); the elected courier answers. The fee is computed from the kilometres
 * the detour adds and the state of the road, and is frozen in the request.
 */
@RestController
@RequiredArgsConstructor
public class DestinationChangeController {

    /** The new place: an address (with coordinates) or a relay point, exactly one; {@code acceptSupplement} confirms the fee. */
    public record PlaceRequest(AddressDTO newDeliveryAddress, UUID newTargetRelayPointId, boolean acceptSupplement) { }

    private final DestinationChangeService service;

    @PostMapping("/api/delivery-needs/{needId}/destination-change/quote")
    public Mono<ResponseEntity<DestinationChangeService.Quote>> quote(@PathVariable UUID needId, @Valid @RequestBody PlaceRequest body,
                                                                      @CurrentUser(required = false) TntSecurityContext ctx) {
        return service.quote(tenant(ctx), needId, user(ctx), place(body)).map(DestinationChangeController::noStore);
    }

    @PostMapping("/api/delivery-needs/{needId}/destination-change")
    public Mono<ResponseEntity<DestinationChangeService.Requested>> request(@PathVariable UUID needId,
                                                                            @Valid @RequestBody PlaceRequest body,
                                                                            @CurrentUser(required = false) TntSecurityContext ctx) {
        return service.request(tenant(ctx), needId, user(ctx), place(body), body.acceptSupplement())
                .map(r -> ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore()).body(r));
    }

    @GetMapping("/api/delivery-needs/{needId}/destination-changes")
    public Mono<ResponseEntity<List<DestinationChangeRequest>>> history(@PathVariable UUID needId,
                                                                        @CurrentUser(required = false) TntSecurityContext ctx) {
        return service.history(needId, user(ctx)).collectList().map(DestinationChangeController::noStore);
    }

    @PostMapping("/api/v1/destination-changes/{requestId}/cancel")
    public Mono<ResponseEntity<DestinationChangeRequest>> cancel(@PathVariable UUID requestId,
                                                                 @CurrentUser(required = false) TntSecurityContext ctx) {
        return service.cancel(tenant(ctx), requestId, user(ctx)).map(DestinationChangeController::noStore);
    }

    /** The courier's inbox: the requests waiting for their answer. */
    @GetMapping("/api/v1/destination-changes/pending")
    public Mono<ResponseEntity<List<DestinationChangeRequest>>> pending(@CurrentUser(required = false) TntSecurityContext ctx) {
        return service.pendingFor(user(ctx)).collectList().map(DestinationChangeController::noStore);
    }

    @PostMapping("/api/v1/destination-changes/{requestId}/accept")
    public Mono<ResponseEntity<DestinationChangeRequest>> accept(@PathVariable UUID requestId,
                                                                 @CurrentUser(required = false) TntSecurityContext ctx) {
        return service.respond(tenant(ctx), requestId, user(ctx), true).map(DestinationChangeController::noStore);
    }

    @PostMapping("/api/v1/destination-changes/{requestId}/refuse")
    public Mono<ResponseEntity<DestinationChangeRequest>> refuse(@PathVariable UUID requestId,
                                                                 @CurrentUser(required = false) TntSecurityContext ctx) {
        return service.respond(tenant(ctx), requestId, user(ctx), false).map(DestinationChangeController::noStore);
    }

    private static DestinationChangeService.Place place(PlaceRequest body) {
        return new DestinationChangeService.Place(body.newDeliveryAddress(), body.newTargetRelayPointId());
    }

    private static <T> ResponseEntity<T> noStore(T body) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }

    private static UUID tenant(TntSecurityContext ctx) {
        user(ctx);
        return ctx.tenantId();
    }

    private static UUID user(TntSecurityContext ctx) {
        if (ctx == null || ctx.userId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return ctx.userId();
    }
}
