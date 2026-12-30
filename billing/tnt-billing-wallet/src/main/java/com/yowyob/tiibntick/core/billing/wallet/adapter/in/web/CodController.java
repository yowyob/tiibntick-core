package com.yowyob.tiibntick.core.billing.wallet.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.billing.wallet.application.service.CodService;
import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import com.yowyob.tiibntick.core.billing.wallet.domain.model.CodCollection;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Cash on delivery (D-373): the sender announces the price of the goods the courier collects at the delivery; the
 * courier remits it to the sender after closing his cash.
 */
@RestController
@RequestMapping("/api/v1/billing")
@Tag(name = "Cash on delivery", description = "Amount collected from the recipient and paid to the sender")
public class CodController {

    private final CodService cod;

    public CodController(CodService cod) {
        this.cod = cod;
    }

    public record DeclareRequest(@NotNull BigDecimal amount) {
    }

    public record RemitRequest(@NotBlank String challengeToken, @NotBlank String code) {
    }

    public record CodView(UUID deliveryId, UUID senderActorId, UUID courierActorId, BigDecimal amount, String currency,
                          String status, boolean cashClosed, Instant updatedAt) {
        static CodView of(CodCollection c) {
            return new CodView(c.deliveryId(), c.senderActorId(), c.courierActorId(), c.amount(), c.currency(),
                    c.status().name(), c.closureId() != null, c.updatedAt());
        }
    }

    public record ChallengeView(UUID deliveryId, String challengeToken, Long expiresInSeconds, String codePreview) {
    }

    @Operation(summary = "Announce the cash on delivery of my delivery",
            description = "Sender only. 403 IDENTITY_REQUIRED without a verified identity; 422 COD_ABOVE_CEILING above the "
                    + "ceiling set by the administrator; 409 COD_TOO_LATE once the delivery is closed or collected.")
    @PutMapping("/deliveries/{deliveryId}/cod")
    @RequirePermission(resource = "payment", action = "process")
    public Mono<CodView> declare(@PathVariable UUID deliveryId, @Valid @RequestBody DeclareRequest body,
                                 @CurrentUser(required = false) TntSecurityContext ctx) {
        return caller(ctx).flatMap(c -> cod.declare(deliveryId, c, body.amount())).map(CodView::of);
    }

    @Operation(summary = "The cash on delivery of a delivery", description = "404 when none was announced.")
    @GetMapping("/deliveries/{deliveryId}/cod")
    @RequirePermission(resource = "wallet", action = "read")
    public Mono<CodView> get(@PathVariable UUID deliveryId, @CurrentUser(required = false) TntSecurityContext ctx) {
        return caller(ctx).flatMap(c -> cod.find(deliveryId)
                .filter(x -> c.equals(x.senderActorId()) || c.equals(x.courierActorId()))
                .switchIfEmpty(Mono.error(() -> new WalletSettlementException("COD_NOT_FOUND", 404,
                        "No cash on delivery for delivery " + deliveryId))))
                .map(CodView::of);
    }

    @Operation(summary = "The cash on delivery I collected or have to collect (courier)")
    @GetMapping("/cod/mine")
    @RequirePermission(resource = "wallet", action = "read")
    public Flux<CodView> mine(@CurrentUser(required = false) TntSecurityContext ctx) {
        return caller(ctx).flatMapMany(cod::ofCourier).map(CodView::of);
    }

    @Operation(summary = "Ask for the code that confirms the remittance to the sender (courier)",
            description = "409 CASH_CLOSURE_REQUIRED until the courier's cash is closed.")
    @PostMapping("/deliveries/{deliveryId}/cod/remit/challenge")
    @RequirePermission(resource = "payment", action = "process")
    public Mono<ChallengeView> remitChallenge(@PathVariable UUID deliveryId,
                                              @CurrentUser(required = false) TntSecurityContext ctx) {
        return caller(ctx).flatMap(c -> cod.remitChallenge(deliveryId, c))
                .map(ch -> new ChallengeView(deliveryId, ch.challengeToken(), ch.expiresInSeconds(), ch.codePreview()));
    }

    @Operation(summary = "Remit the cash on delivery to the sender with the code (courier)")
    @PostMapping("/deliveries/{deliveryId}/cod/remit")
    @RequirePermission(resource = "payment", action = "process")
    public Mono<CodView> remit(@PathVariable UUID deliveryId, @Valid @RequestBody RemitRequest body,
                               @CurrentUser(required = false) TntSecurityContext ctx) {
        return caller(ctx).flatMap(c -> cod.remit(deliveryId, c, body.challengeToken(), body.code()))
                .map(CodView::of);
    }

    private static Mono<UUID> caller(TntSecurityContext ctx) {
        return ctx == null || ctx.userId() == null
                ? Mono.error(new AccessDeniedException("Authentication required")) : Mono.just(ctx.userId());
    }

    @ExceptionHandler(WalletSettlementException.class)
    public Mono<ProblemDetail> onSettlement(WalletSettlementException ex) {
        return Mono.just(MoneyProblems.of(ex));
    }

    @ExceptionHandler(org.springframework.web.reactive.function.client.WebClientResponseException.class)
    public Mono<ProblemDetail> onKernelError(
            org.springframework.web.reactive.function.client.WebClientResponseException ex) {
        return new WalletExceptionHandler().handleKernelError(ex);
    }
}
