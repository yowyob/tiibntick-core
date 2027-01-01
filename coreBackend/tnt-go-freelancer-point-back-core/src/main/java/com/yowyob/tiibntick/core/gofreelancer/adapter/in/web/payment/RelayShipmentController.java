package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.payment;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AnnouncementRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AnnouncementResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.DeliveryNeedRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.DeliveryNeedResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.SubscriptionResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.dto.DeliveryPaymentDtos.SelectionChallengeRequest;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.dto.DeliveryPaymentDtos.SelectionChallengeResponse;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.dto.DeliveryPaymentDtos.SelectionConfirmRequest;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.dto.DeliveryPaymentDtos.SelectionConfirmResponse;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayShipmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Counter shipments of the caller's current relay point (D-230): created by the team
 * ({@code relay-point-shipment:create}), paid by the owner and the managers ({@code relay-point-shipment:select}).
 * The client and payer is the owner's account; see {@link RelayShipmentService}.
 */
@RestController
@RequestMapping("/api/v1/gofp/relay-point-profiles/mine/shipments")
@RequiredArgsConstructor
public class RelayShipmentController {

    private final RelayShipmentService service;
    private final com.yowyob.tiibntick.core.gofreelancer.application.service.RelayDispatchService dispatch;

    /** D-423: a shipment handed directly to one of the point's own drivers. */
    public record DispatchBody(@Valid @jakarta.validation.constraints.NotNull DeliveryNeedRequestDTO need,
                               @jakarta.validation.constraints.NotNull UUID driverId) {}

    @GetMapping
    public Flux<AnnouncementResponseDTO> list(@CurrentUser(required = false) TntSecurityContext ctx) {
        return service.list(ctx);
    }

    @PostMapping("/announcements")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<AnnouncementResponseDTO> createAnnouncement(@Valid @RequestBody AnnouncementRequestDTO request,
                                                            @CurrentUser(required = false) TntSecurityContext ctx) {
        return service.createAnnouncement(ctx, request);
    }

    @PostMapping("/delivery-needs")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<DeliveryNeedResponseDTO> createDeliveryNeed(@Valid @RequestBody DeliveryNeedRequestDTO request,
                                                            @CurrentUser(required = false) TntSecurityContext ctx) {
        return service.createDeliveryNeed(ctx, request);
    }

    /** The point's own drivers with their availability (AVAILABLE, BUSY, PAUSED): the ones to dispatch are AVAILABLE. */
    @GetMapping("/dispatch/drivers")
    public Flux<com.yowyob.tiibntick.core.gofreelancer.application.service.RelayDispatchService.DispatchDriver> dispatchDrivers(
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return dispatch.drivers(ctx);
    }

    /** Creates the shipment and elects the chosen driver at once; the delivery exists when this answers. */
    @PostMapping("/dispatch")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<DeliveryNeedResponseDTO> createAndDispatch(@Valid @RequestBody DispatchBody body,
                                                           @CurrentUser(required = false) TntSecurityContext ctx) {
        return dispatch.createAndDispatch(ctx, body.need(), body.driverId());
    }

    @GetMapping("/{announcementId}/responses")
    public Flux<SubscriptionResponseDTO> responses(@PathVariable UUID announcementId,
                                                   @CurrentUser(required = false) TntSecurityContext ctx) {
        return service.responses(ctx, announcementId);
    }

    @PostMapping("/{announcementId}/responses/{responseId}/selection/challenge")
    public Mono<SelectionChallengeResponse> challenge(@PathVariable UUID announcementId, @PathVariable UUID responseId,
                                                      @Valid @RequestBody(required = false) SelectionChallengeRequest body,
                                                      @CurrentUser(required = false) TntSecurityContext ctx) {
        return service.challenge(ctx, announcementId, responseId, body != null ? body.paymentMode() : null);
    }

    @PostMapping("/{announcementId}/responses/{responseId}/selection/confirm")
    public Mono<SelectionConfirmResponse> confirm(@PathVariable UUID announcementId, @PathVariable UUID responseId,
                                                  @Valid @RequestBody SelectionConfirmRequest body,
                                                  @CurrentUser(required = false) TntSecurityContext ctx) {
        return service.confirm(ctx, announcementId, responseId, body);
    }

    @ExceptionHandler(WalletSettlementException.class)
    public Mono<ProblemDetail> onSettlement(WalletSettlementException ex) {
        return Mono.just(PaymentProblems.of(ex));
    }
}
