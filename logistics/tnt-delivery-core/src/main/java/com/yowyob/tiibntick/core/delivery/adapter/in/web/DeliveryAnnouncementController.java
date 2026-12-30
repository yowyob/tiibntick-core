package com.yowyob.tiibntick.core.delivery.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.delivery.adapter.in.web.request.CreateAnnouncementRequest;
import com.yowyob.tiibntick.core.delivery.adapter.in.web.request.RespondToAnnouncementRequest;
import com.yowyob.tiibntick.core.delivery.adapter.in.web.response.DeliveryAnnouncementResponse;
import com.yowyob.tiibntick.core.delivery.adapter.in.web.response.DeliveryAnnouncementResponseMapper;
import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryAnnouncementUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryQueryUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.CreateDeliveryAnnouncementCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.RespondToAnnouncementCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.SelectAnnouncementResponseCommand;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * REST controller for delivery announcement management.
 * Exposes TiiBnPick-style announcement lifecycle endpoints.
 *
 * @author MANFOUO Braun
 */
@Tag(name = "Delivery Announcements", description = "TiiBnPick — Client delivery announcements and driver bidding")
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/delivery-announcements")
@RequiredArgsConstructor
public class DeliveryAnnouncementController {

    private final DeliveryAnnouncementUseCase announcementUseCase;
    private final DeliveryQueryUseCase queryUseCase;

    private com.yowyob.tiibntick.core.auth.application.port.in.IAccountEligibility eligibility;

    /** D-368: optional; when present, a declared value above the administrator's threshold asks for a verified identity. */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setEligibility(com.yowyob.tiibntick.core.auth.application.port.in.IAccountEligibility eligibility) {
        this.eligibility = eligibility;
    }

    @Operation(summary = "Publish a new delivery announcement")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<DeliveryAnnouncementResponse> publish(
            @PathVariable UUID tenantId,
            @Valid @RequestBody CreateAnnouncementRequest req,
            @io.swagger.v3.oas.annotations.Parameter(hidden = true)
            @CurrentUser(required = false) com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {

        CreateDeliveryAnnouncementCommand cmd = req.toCommand(tenantId);
        return com.yowyob.tiibntick.core.auth.application.port.in.IdentityGuard
                .requireForDeclaredValue(eligibility, ctx, req.declaredValue())
                .then(Mono.defer(() -> announcementUseCase.publishAnnouncement(cmd)))
                .map(DeliveryAnnouncementResponseMapper::toResponse);
    }

    @Operation(summary = "Get announcement by ID")
    @GetMapping("/{announcementId}")
    public Mono<DeliveryAnnouncementResponse> getById(
            @PathVariable UUID tenantId,
            @PathVariable UUID announcementId,
            @RequestParam(required = false) UUID viewerDeliveryPersonId) {
        return queryUseCase.findAnnouncementById(tenantId, announcementId)
                .map(a -> viewerDeliveryPersonId != null
                        ? DeliveryAnnouncementResponseMapper.toCandidateResponse(a, viewerDeliveryPersonId)
                        : DeliveryAnnouncementResponseMapper.toResponse(a));
    }

    @Operation(summary = "List open announcements (PUBLISHED or IN_NEGOTIATION)")
    @GetMapping("/open")
    public Flux<DeliveryAnnouncementResponse> listOpen(@PathVariable UUID tenantId) {
        return queryUseCase.findOpenAnnouncements(tenantId)
                .map(DeliveryAnnouncementResponseMapper::toResponse);
    }

    @Operation(summary = "List announcements by client")
    @GetMapping("/client/{clientId}")
    public Flux<DeliveryAnnouncementResponse> listByClient(
            @PathVariable UUID tenantId,
            @PathVariable UUID clientId) {
        return queryUseCase.findAnnouncementsByClient(tenantId, clientId)
                .map(DeliveryAnnouncementResponseMapper::toResponse);
    }

    @Operation(summary = "Delivery person responds to an announcement")
    @PostMapping("/{announcementId}/responses")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<DeliveryAnnouncementResponse> respond(
            @PathVariable UUID tenantId,
            @PathVariable UUID announcementId,
            @Valid @RequestBody RespondToAnnouncementRequest req) {

        RespondToAnnouncementCommand cmd = new RespondToAnnouncementCommand(
                tenantId, announcementId, req.deliveryPersonId(),
                req.estimatedArrivalTime(), req.note(),
                req.proposedPrice(), req.proposedCurrency());
        return announcementUseCase.respondToAnnouncement(cmd)
                .map(DeliveryAnnouncementResponseMapper::toResponse);
    }

    @Operation(summary = "Client selects a delivery person's response")
    @PostMapping("/{announcementId}/responses/{responseId}/select")
    public Mono<DeliveryAnnouncementResponse> selectResponse(
            @PathVariable UUID tenantId,
            @PathVariable UUID announcementId,
            @PathVariable UUID responseId,
            @RequestHeader(value = "X-Client-Id", required = false) String clientIdHeader,
            @io.swagger.v3.oas.annotations.Parameter(hidden = true) @CurrentUser(required = false) TntUserIdentity caller) {

        SelectAnnouncementResponseCommand cmd = new SelectAnnouncementResponseCommand(
                tenantId, announcementId, resolveClientId(clientIdHeader, caller), responseId);
        return announcementUseCase.selectResponse(cmd)
                .map(DeliveryAnnouncementResponseMapper::toResponse);
    }

    @Operation(summary = "Client cancels their announcement")
    @DeleteMapping("/{announcementId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> cancel(
            @PathVariable UUID tenantId,
            @PathVariable UUID announcementId,
            @RequestHeader(value = "X-Client-Id", required = false) String clientIdHeader,
            @io.swagger.v3.oas.annotations.Parameter(hidden = true) @CurrentUser(required = false) TntUserIdentity caller) {
        return announcementUseCase.cancelAnnouncement(tenantId, announcementId, resolveClientId(clientIdHeader, caller));
    }

    /**
     * The client acting on the announcement: the authenticated user, always — a header must not let one user act as
     * another (audit 2026-12-25, F1). {@code X-Client-Id} only counts for a call that carries no user (a platform
     * backend acting for a client), and only when it is a UUID: it is also the header a platform backend sends to say
     * <em>which platform</em> calls (a client id such as {@code mobile-prod-a6eee636}, not a UUID).
     */
    public static UUID resolveClientId(String clientIdHeader, TntUserIdentity caller) {
        if (caller != null && caller.userId() != null) {
            return caller.userId();
        }
        if (clientIdHeader != null) {
            try {
                return UUID.fromString(clientIdHeader.trim());
            } catch (IllegalArgumentException notAUuid) {
                // a platform client id: not a client
            }
        }
        throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,
                "The client of the announcement is unknown: send a user token or an X-Client-Id header holding the client's UUID");
    }
}
