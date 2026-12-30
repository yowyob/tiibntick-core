package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.IncomingParcelsUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

/**
 * The parcels sent to the caller (LA-1ter, D-310): the recipient finds their parcels here, then opens the parcel chat
 * with the {@code deliveryId} of an item (context {@code PARCEL}). Read only, never cached, no code in the answer.
 * Same family of routes as the parcel codes: the recipient is the person the delivery code is sent to.
 */
@RestController
@RequestMapping("/api/v1/parcel-codes")
@RequiredArgsConstructor
public class IncomingParcelsController {

    private final IncomingParcelsUseCase incoming;

    @GetMapping("/incoming")
    public Mono<ResponseEntity<IncomingParcelsUseCase.IncomingPage>> incoming(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "" + IncomingParcelsUseCase.DEFAULT_SIZE) int size,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        if (ctx == null || ctx.userId() == null) {
            return Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required"));
        }
        return incoming.incoming(ctx.userId(), ctx.tenantId(), page, size)
                .map(p -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(p));
    }
}
