package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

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

    private final AnnouncementUseCase announcementUseCase;
    private final com.yowyob.tiibntick.core.gofreelancer.application.service.FreelancerWhereaboutsResolver whereabouts;
    private final com.yowyob.tiibntick.core.gofreelancer.application.service.AnnouncementAccessGuard access;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<AnnouncementResponseDTO> createAnnouncement(@RequestBody AnnouncementRequestDTO request,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false) com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return access.clientIdFor(request.getClientId(), ctx)
                .flatMap(clientId -> {
                    request.setClientId(clientId);
                    return announcementUseCase.createAnnouncement(request);
                });
    }

    @GetMapping
    public Flux<AnnouncementResponseDTO> getAllAnnouncements() {
        return announcementUseCase.getAllAnnouncements();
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
                .flatMapMany(criteria -> announcementUseCase.getNearbyAnnouncementsFor(criteria, caller));
    }

    /**
     * D-228 — the announcements of the caller (the client is always the token's user). The BFF of a relay point lists
     * its owner's shipments with this, instead of {@code /client/{id}} which answers for any id without a check.
     */
    @GetMapping("/mine")
    public Flux<AnnouncementResponseDTO> getMyAnnouncements(
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false)
            com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return access.clientIdFor(null, ctx).flatMapMany(announcementUseCase::getAnnouncementsByClientId);
    }

    @GetMapping("/client/{clientId}")
    public Flux<AnnouncementResponseDTO> getAnnouncementsByClientId(@PathVariable UUID clientId) {
        return announcementUseCase.getAnnouncementsByClientId(clientId);
    }

    @GetMapping("/{id}")
    public Mono<AnnouncementResponseDTO> getAnnouncement(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID viewerFreelancerId) {
        if (viewerFreelancerId != null) {
            return announcementUseCase.getAnnouncementForCandidate(id, viewerFreelancerId);
        }
        return announcementUseCase.getAnnouncement(id);
    }

    @PutMapping("/{id}")
    public Mono<AnnouncementResponseDTO> updateAnnouncement(
            @PathVariable UUID id, @RequestBody AnnouncementRequestDTO request,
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
    public Mono<AnnouncementResponseDTO> publishAnnouncement(@PathVariable UUID id) {
        return announcementUseCase.publishAnnouncement(id);
    }

    @PostMapping("/{id}/respond")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<AnnouncementResponseDTO> respond(
            @PathVariable("id") UUID announcementId,
            @RequestBody RespondAnnouncementRequestDTO request,
            @com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser(required = false) com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext ctx) {
        return access.courierIdFor(request.getFreelancerId(), ctx)
                .flatMap(freelancerId -> {
                    request.setFreelancerId(freelancerId);
                    return announcementUseCase.respondToAnnouncement(announcementId, request);
                });
    }

    @PostMapping("/{id}/subscribe")
    public Mono<ResponseEntity<Void>> subscribe(
            @PathVariable("id") UUID announcementId,
            @RequestBody SubscriptionRequestDTO request,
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
            @RequestBody AssignFreelancerRequestDTO request,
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
        return access.requireSelfCourierOrStaff(freelancerId, ctx)
                .thenMany(Flux.defer(() -> announcementUseCase.getSubscriptionsByFreelancerId(freelancerId)));
    }
}
