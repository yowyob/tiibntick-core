package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.RelayDepositUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayPointAccessGuard;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.RelayRetrievalException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayDeposit;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayDepositStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Parcels deposited at relay points.
 *
 * <p>Access: the deposits of a relay point are read by its owner or staff; the deposits of a client
 * by that client or staff; a deposit is handed over (retrieve) by the owner of the relay point that
 * holds it, or staff, and only with the recipient's code (checked by the service against the
 * delivery's code).
 */
@RestController
@RequestMapping("/api/relay-deposits")
@RequiredArgsConstructor
public class RelayDepositController {

    private final RelayDepositUseCase relayDepositUseCase;
    private final RelayPointAccessGuard guard;

    private com.yowyob.tiibntick.core.auth.application.port.in.IAccountEligibility eligibility;

    /** Optional: handing a parcel over at a relay point asks for a verified identity when the administrator switched that on. */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setEligibility(com.yowyob.tiibntick.core.auth.application.port.in.IAccountEligibility eligibility) {
        this.eligibility = eligibility;
    }

    /** Deposits held by the caller's own relay points. */
    @GetMapping("/mine")
    public Flux<RelayDeposit> getMyDeposits(@CurrentUser(required = false) TntSecurityContext ctx) {
        return guard.myRelayPointsWith(ctx, a -> a.hasPermission("relay-point", "read"))
                .map(GofpRelayPoint::getCoreRelayPointId)
                .distinct()
                .concatMap(relayDepositUseCase::getDepositsByRelayPointId);
    }

    @GetMapping("/relay-point/{relayPointId}")
    public Flux<RelayDeposit> getDepositsByRelayPoint(
            @PathVariable UUID relayPointId,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return guard.requireOnPoint(relayPointId, ctx, a -> a.hasPermission("relay-point", "read"))
                .flatMapMany(rp -> relayDepositUseCase.getDepositsByRelayPointId(rp.getCoreRelayPointId()));
    }

    /**
     * Counter view of the deposits of the caller's own relay points: each deposit as above, with the real end of its
     * custody period and the reminders scheduled for it. Added next to {@code /mine}, whose answer is unchanged.
     */
    @GetMapping("/mine/storage")
    public Flux<RelayDepositStorage> getMyDepositsStorage(@CurrentUser(required = false) TntSecurityContext ctx) {
        return guard.myRelayPointsWith(ctx, a -> a.hasPermission("relay-point", "read"))
                .map(GofpRelayPoint::getCoreRelayPointId)
                .distinct()
                .concatMap(relayDepositUseCase::getStorageViewsByRelayPointId);
    }

    /** Counter view of the deposits of one relay point, same guard as {@code /relay-point/{id}}. */
    @GetMapping("/relay-point/{relayPointId}/storage")
    public Flux<RelayDepositStorage> getDepositsStorageByRelayPoint(
            @PathVariable UUID relayPointId,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return guard.requireOnPoint(relayPointId, ctx, a -> a.hasPermission("relay-point", "read"))
                .flatMapMany(rp -> relayDepositUseCase.getStorageViewsByRelayPointId(rp.getCoreRelayPointId()));
    }

    @GetMapping("/client/{clientId}")
    public Flux<RelayDeposit> getDepositsByClient(
            @PathVariable UUID clientId,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return guard.requireSelfOrStaff(clientId, ctx)
                .thenMany(Flux.defer(() -> relayDepositUseCase.getDepositsByClientId(clientId)));
    }

    /** The handover code travels in the body: a query string ends up in access logs and proxies. */
    public record RetrieveRequest(@Size(max = TntInputLimits.SHORT_TEXT) String otpCode,
                                  /** D-374: counter staff passes a closed relay with a reason (3-500 characters), logged. */
                                  @Size(max = TntInputLimits.LONG_TEXT) String overrideReason) {
        public RetrieveRequest(String otpCode) {
            this(otpCode, null);
        }
    }

    @PatchMapping("/{id}/retrieve")
    public Mono<ResponseEntity<RelayDeposit>> markAsRetrieved(
            @PathVariable UUID id,
            // D-190: a missing code is a 422 PICKUP_CODE_INVALID from the service, not a 400 of the binding.
            // The query parameter stays accepted for the apps not yet moved to the body (deprecated).
            @RequestParam(name = "otpCode", required = false) String otpCodeParam,
            @Valid @RequestBody(required = false) RetrieveRequest body,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        String otpCode = body != null && body.otpCode() != null && !body.otpCode().isBlank() ? body.otpCode() : otpCodeParam;
        // D-190: refusals are typed (RelayRetrievalException) and answered by GlobalExceptionHandler —
        // 422 PICKUP_CODE_INVALID, 404, 409, 403 (access), 500 generic — instead of one empty 400.
        return com.yowyob.tiibntick.core.auth.application.port.in.IdentityGuard.require(eligibility, ctx,
                        com.yowyob.tiibntick.core.auth.domain.model.IdentityScope.RELAY_OPS)
                .then(Mono.defer(() -> relayDepositUseCase.findById(id)))
                .switchIfEmpty(Mono.error(() -> RelayRetrievalException.notFound(
                        RelayRetrievalException.RELAY_DEPOSIT_NOT_FOUND, "Dépôt introuvable : " + id, null)))
                .flatMap(deposit -> guard.requireOnPoint(deposit.getRelayPointId(), ctx,
                        a -> a.hasPermission("delivery", "relay-handoff")))
                .then(Mono.defer(() -> relayDepositUseCase.markAsRetrieved(id, otpCode,
                        body != null ? body.overrideReason() : null, ctx != null ? ctx.userId() : null)))
                .map(ResponseEntity::ok);
    }
}
