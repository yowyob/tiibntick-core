package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AnnouncementRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AnnouncementResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AssignFreelancerRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.RespondAnnouncementRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.SubscriptionRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.SubscriptionResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.AnnouncementUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Inbound REST adapter for announcement management.
 * Orchestrates delivery-core announcement lifecycle via {@link AnnouncementUseCase}.
 *
 * @author MANFOUO BRAUN
 */
@RestController
@RequestMapping("/api/announcements")
@RequiredArgsConstructor
public class AnnouncementController {

    private com.yowyob.tiibntick.core.auth.application.port.in.IAccountEligibility eligibility;

    /** Optional: when present, taking a delivery asks for a verified identity if the administrator switched that on. */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setEligibility(com.yowyob.tiibntick.core.auth.application.port.in.IAccountEligibility eligibility) {
        this.eligibility = eligibility;
    }


    private final AnnouncementUseCase announcementUseCase;
    private final com.yowyob.tiibntick.core.gofreelancer.application.service.FreelancerWhereaboutsResolver whereabouts;
    private final com.yowyob.tiibntick.core.gofreelancer.application.service.AnnouncementAccessGuard access;
    private final com.yowyob.tiibntick.core.gofreelancer.application.service.CounterShipmentMask counterMask;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<AnnouncementResponseDTO> createAnnouncement(@Valid @RequestBody AnnouncementRequestDTO request,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false) com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        // the terms of use the platform requires must be accepted before a parcel is put on offer (D-377)
        return com.yowyob.tiibntick.core.auth.application.port.in.IdentityGuard.requireTerms(eligibility, ctx)
                .then(Mono.defer(() -> com.yowyob.tiibntick.core.auth.application.port.in.IdentityGuard.requireForDeclaredValue(eligibility, ctx,
                        request.getPacket() == null ? null : request.getPacket().getDeclaredValue())))
                .then(Mono.defer(() -> access.clientIdFor(request.getClientId(), ctx)))
                .flatMap(clientId -> {
                    request.setClientId(clientId);
                    return announcementUseCase.createAnnouncement(request);
                });
    }

    /** Open announcements as a candidate sees them: no phone, no e-mail, no exact address (audit F1). */
    @GetMapping
    public Flux<AnnouncementResponseDTO> getAllAnnouncements(
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false) com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return announcementUseCase.getAllAnnouncements().concatMap(a -> viewFor(a, ctx));
    }

    /**
     * Annonces ouvertes visibles du livreur appelant : dans un rayon (15 km par défaut,
     * {@code tnt.gofp.announcements.nearby-radius-km}) autour de {@code lat/lng} — ou, à défaut,
     * de sa dernière position connue — avec repli « même ville » ({@code city}, ou la ville de son
     * profil) quand une position manque. Sans position ni ville : toutes les annonces ouvertes.
     * Mêmes champs que {@code GET /api/announcements} ; authentification exigée comme le reste
     * de {@code /api/**}.
     */
    @GetMapping("/nearby")
    public Flux<AnnouncementResponseDTO> getNearbyAnnouncements(
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng,
            @RequestParam(required = false) Double radiusKm,
            @RequestParam(required = false) String city,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        UUID caller = ctx != null ? ctx.userId() : null;
        return whereabouts.resolve(lat, lng, radiusKm, city, caller)
                .flatMapMany(criteria -> announcementUseCase.getNearbyAnnouncementsFor(criteria, caller))
                .concatMap(a -> viewFor(a, ctx));
    }

    /**
     * D-228 — the announcements of the caller (the client is always the token's user). The BFF of a relay point lists
     * its owner's shipments with this, instead of {@code /client/{id}} which answers for any id without a check.
     */
    @GetMapping("/mine")
    public Flux<AnnouncementResponseDTO> getMyAnnouncements(
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        // D-422: what was taken at a relay point counter belongs to that point, not to this client profile
        return counterMask.announcements(
                access.clientIdFor(null, ctx).flatMapMany(announcementUseCase::getAnnouncementsByClientId));
    }

    /** D-228: the announcements of that client — the client himself or staff; another id is refused (403). */
    @GetMapping("/client/{clientId}")
    public Flux<AnnouncementResponseDTO> getAnnouncementsByClientId(@PathVariable UUID clientId,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false) com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return counterMask.announcements(
                access.clientIdFor(clientId, ctx).flatMapMany(announcementUseCase::getAnnouncementsByClientId));
    }

    @GetMapping("/{id}")
    public Mono<AnnouncementResponseDTO> getAnnouncement(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID viewerFreelancerId,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false) com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        if (viewerFreelancerId != null) {
            // the viewer is the caller's own courier id, never another courier's
            return access.courierIdFor(viewerFreelancerId, ctx)
                    .flatMap(own -> announcementUseCase.getAnnouncementForCandidate(id, own))
                    .flatMap(a -> viewFor(a, ctx));
        }
        return announcementUseCase.getAnnouncement(id).flatMap(a -> viewFor(a, ctx));
    }

    /** The full announcement for its client, the chosen courier and staff; the masked one for everybody else. */
    private Mono<AnnouncementResponseDTO> viewFor(AnnouncementResponseDTO dto,
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return access.canSeeFullDetails(dto, ctx)
                .map(full -> full ? dto
                        : com.yowyob.tiibntick.core.gofreelancer.application.service.AnnouncementViews.maskedForCandidates(dto));
    }

    @PutMapping("/{id}")
    public Mono<AnnouncementResponseDTO> updateAnnouncement(
            @PathVariable UUID id, @Valid @RequestBody AnnouncementRequestDTO request,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false) com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return access.requireOwner(id, ctx).then(Mono.defer(() -> announcementUseCase.updateAnnouncement(id, request)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deleteAnnouncement(@PathVariable UUID id,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false) com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return access.requireOwner(id, ctx).then(Mono.defer(() -> announcementUseCase.deleteAnnouncement(id)));
    }

    @PatchMapping("/{id}/publish")
    public Mono<AnnouncementResponseDTO> publishAnnouncement(@PathVariable UUID id,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false) com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return access.requireOwner(id, ctx).then(Mono.defer(() -> announcementUseCase.publishAnnouncement(id)));
    }

    @PostMapping("/{id}/respond")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<AnnouncementResponseDTO> respond(
            @PathVariable("id") UUID announcementId,
            @Valid @RequestBody RespondAnnouncementRequestDTO request,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false) com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return com.yowyob.tiibntick.core.auth.application.port.in.IdentityGuard.require(eligibility, ctx, com.yowyob.tiibntick.core.auth.domain.model.IdentityScope.DELIVERY)

                .then(Mono.defer(() -> access.courierIdFor(request.getFreelancerId(), ctx)))
                .flatMap(freelancerId -> {
                    request.setFreelancerId(freelancerId);
                    return announcementUseCase.respondToAnnouncement(announcementId, request);
                });
    }

    @PostMapping("/{id}/subscribe")
    public Mono<ResponseEntity<Void>> subscribe(
            @PathVariable("id") UUID announcementId,
            @Valid @RequestBody SubscriptionRequestDTO request,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false) com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return access.courierIdFor(request.getFreelancerId(), ctx)
                .flatMap(freelancerId -> {
                    RespondAnnouncementRequestDTO respond = new RespondAnnouncementRequestDTO();
                    respond.setFreelancerId(freelancerId);
                    return announcementUseCase.respondToAnnouncement(announcementId, respond);
                })
                .then(Mono.just(ResponseEntity.accepted().<Void>build()));
    }

    /** Lot C-54b — owner of the announcement, owner of its delivery need, or staff (403 otherwise, 404 if unknown). */
    @GetMapping("/{id}/subscriptions")
    public Flux<SubscriptionResponseDTO> getSubscriptions(
            @PathVariable("id") UUID announcementId,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return access.requireCanReadApplications(announcementId, ctx)
                .thenMany(Flux.defer(() -> announcementUseCase.getSubscriptionsForAnnouncement(announcementId)));
    }

    @PostMapping("/{id}/assign")
    public Mono<ResponseEntity<AnnouncementResponseDTO>> assignFreelancer(
            @PathVariable("id") UUID announcementId,
            @Valid @RequestBody AssignFreelancerRequestDTO request,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false) com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        // Lot C-46 : le client est celui de l'annonce, jamais celui du corps.
        return access.requireCanElect(announcementId, request.getResponseId(), request.getFreelancerId(), ctx)
                .flatMap(announcement -> request.getResponseId() != null
                        ? announcementUseCase.assignResponse(announcementId, announcement.clientId(), request.getResponseId())
                        : announcementUseCase.assignFreelancer(announcementId, request.getFreelancerId()))
                .map(ResponseEntity::ok);
    }

    @GetMapping("/subscriptions/freelancer/{freelancerId}")
    public Flux<AnnouncementResponseDTO> getFreelancerSubscriptions(
            @PathVariable UUID freelancerId,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        // Lot C-54b — that courier himself (gofp or core id) or staff.
        // D-407: answering an announcement does not give its phones and exact addresses: only the courier chosen for it
        // (and its client, and staff) get the full view, like in the open list
        return access.requireSelfCourierOrStaff(freelancerId, ctx)
                .thenMany(Flux.defer(() -> announcementUseCase.getSubscriptionsByFreelancerId(freelancerId)))
                .concatMap(a -> viewFor(a, ctx));
    }
}
