package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.DeliveryNeedUseCase;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.DeliveryNeedRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.DeliveryNeedResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.FreelancerCandidateDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AssignFreelancerRequestDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RestController
@RequestMapping("/api/delivery-needs")
@RequiredArgsConstructor
public class DeliveryNeedController {

    private final DeliveryNeedUseCase deliveryNeedUseCase;
    private final com.yowyob.tiibntick.core.gofreelancer.application.service.CounterShipmentMask counterMask;

    /**
     * Identité de l'appelant, ou {@code null} si le contexte est absent.
     *
     * <p>On retient {@code userId()} et non {@code actorId()} : {@code actorId} pointe vers
     * {@code DelivererProfile}/{@code FreelancerProfile} de {@code tnt-actor-core}, un espace
     * d'identité sans rapport avec {@code delivery_needs.user_id}. Ce dernier vit dans l'espace
     * {@code gofp_users.core_user_id} (la table héritée {@code users} et sa clé étrangère ont disparu
     * à la clôture gdd-final).
     *
     * <p>Pourquoi {@code required = false} plutôt que {@code @CurrentUser} seul : la chaîne de
     * sécurité ({@code TntSecurityConfig @Order(20)}) refuse déjà les requêtes non authentifiées
     * sur {@code /api/**} avant que le contrôleur soit atteint. {@code required = false} n'est
     * donc pas une porte dérobée : un {@code null} passé ici est refusé par la garde d'ownership
     * du service ({@code resolveOwner} lève {@code AccessDeniedException} depuis le lot 25.1).
     * Le seul intérêt de {@code required = false} est de laisser le service porter l'échec
     * explicitement plutôt que de déléguer un 401 opaque au résolveur Spring.
     */
    private static UUID callerId(TntSecurityContext ctx) {
        return ctx != null ? ctx.userId() : null;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<DeliveryNeedResponseDTO> createDeliveryNeed(
            @Valid @RequestBody DeliveryNeedRequestDTO request,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        // the terms of use the platform requires must be accepted before a parcel is put on offer (D-377)
        return com.yowyob.tiibntick.core.auth.application.port.in.IdentityGuard.requireTerms(eligibility, ctx)
                .then(Mono.defer(() -> com.yowyob.tiibntick.core.auth.application.port.in.IdentityGuard
                        .requireForDeclaredValue(eligibility, ctx, declaredValueOf(request))))
                .then(Mono.defer(() -> deliveryNeedUseCase.createDeliveryNeed(request, callerId(ctx))));
    }

    private com.yowyob.tiibntick.core.auth.application.port.in.IAccountEligibility eligibility;

    /** D-368: optional; when present, a declared value above the administrator's threshold asks for a verified identity. */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setEligibility(com.yowyob.tiibntick.core.auth.application.port.in.IAccountEligibility eligibility) {
        this.eligibility = eligibility;
    }

    private static java.math.BigDecimal declaredValueOf(DeliveryNeedRequestDTO request) {
        return request == null || request.getPacket() == null ? null : request.getPacket().getDeclaredValue();
    }

    @GetMapping("/{id}")
    public Mono<DeliveryNeedResponseDTO> getDeliveryNeed(
            @PathVariable UUID id,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return deliveryNeedUseCase.getDeliveryNeed(id, callerId(ctx));
    }

    @GetMapping("/user/{userId}")
    public Flux<DeliveryNeedResponseDTO> getDeliveryNeedsByUser(
            @PathVariable UUID userId,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        // D-422: a need taken at a relay point counter belongs to that point, not to this client profile
        return counterMask.needs(deliveryNeedUseCase.getDeliveryNeedsByUserId(userId, callerId(ctx)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deleteDeliveryNeed(
            @PathVariable UUID id,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return deliveryNeedUseCase.deleteDeliveryNeed(id, callerId(ctx));
    }

    @GetMapping("/{id}/candidates")
    public Flux<FreelancerCandidateDTO> getCandidatesWithPricing(
            @PathVariable UUID id,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return deliveryNeedUseCase.getCandidatesWithPricing(id, callerId(ctx));
    }

    @PostMapping("/{id}/assign")
    public Mono<ResponseEntity<DeliveryNeedResponseDTO>> assignFreelancer(
            @PathVariable UUID id,
            @Valid @RequestBody AssignFreelancerRequestDTO request,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return deliveryNeedUseCase.assignFreelancer(id, request.getFreelancerId(), callerId(ctx),
                        com.yowyob.tiibntick.core.gofreelancer.application.service.RelayPointAccessGuard.isStaff(ctx))
                .map(ResponseEntity::ok);
    }
}
