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

    @Operation(summary = "Publish a new delivery announcement")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<DeliveryAnnouncementResponse> publish(
            @PathVariable UUID tenantId,
            @Valid @RequestBody CreateAnnouncementRequest req) {

        CreateDeliveryAnnouncementCommand cmd = req.toCommand(tenantId);
        return announcementUseCase.publishAnnouncement(cmd)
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
     * The client acting on the announcement. {@code X-Client-Id} is also the header a platform backend sends to say
     * <em>which platform</em> calls (a client id such as {@code mobile-prod-a6eee636}, not a UUID), so it only counts
     * here when it is a UUID; otherwise the client is the authenticated user, as for every other route.
     */
    public static UUID resolveClientId(String clientIdHeader, TntUserIdentity caller) {
        if (clientIdHeader != null) {
            try {
                return UUID.fromString(clientIdHeader.trim());
            } catch (IllegalArgumentException notAUuid) {
                // a platform client id: fall through to the caller's identity
            }
        }
        if (caller != null && caller.userId() != null) {
            return caller.userId();
        }
        throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,
                "The client of the announcement is unknown: send a user token or an X-Client-Id header holding the client's UUID");
    }
}
