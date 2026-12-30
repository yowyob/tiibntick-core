package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.FreelancerUpdateRequest;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.SubscriptionStatusResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.FreelancerDetailsResponse;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.FreelancerProfileUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.SubscriptionUseCase;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.service.FreelancerOwnershipGuard;
import com.yowyob.tiibntick.core.gofreelancer.application.service.SelfOrAdmin;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Inbound REST adapter for delivery person profile management.
 * Delegates to the FreelancerProfileUseCase inbound port.
 *
 * @author MANFOUO BRAUN
 */
@RestController
@RequestMapping("/api/freelancers")
@RequiredArgsConstructor
public class GofpFreelancerController {

    private final FreelancerProfileUseCase profileUseCase;
    private final SubscriptionUseCase subscriptionUseCase;
    private final FreelancerOwnershipGuard ownership;

    /**
     * The courier himself (or an administrator) gets the full profile; anyone else only the public view (name,
     * vehicle) — e-mail, phone, NUI and identity documents are never shown to a third party (audit F1).
     */
    @GetMapping("/{id}")
    public Mono<ResponseEntity<FreelancerDetailsResponse>> getProfile(@PathVariable UUID id,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        if (SelfOrAdmin.callerId(ctx) == null) {
            return Mono.error(new org.springframework.security.access.AccessDeniedException(
                    "An authenticated user is required"));
        }
        return profileUseCase.getProfile(id)
                .flatMap(full -> isOwnerOrAdmin(id, ctx)
                        .map(owner -> owner ? full : full.publicView()))
                .map(ResponseEntity::ok)
                .onErrorResume(this::mapNotFound);
    }

    @PutMapping("/{id}")
    public Mono<ResponseEntity<Void>> updateProfile(
            @PathVariable UUID id,
            @Valid @RequestBody FreelancerUpdateRequest request,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return ownership.check(id, SelfOrAdmin.callerId(ctx), SelfOrAdmin.isAdmin(ctx))
                .then(Mono.defer(() -> profileUseCase.updateProfile(id, request)))
                .then(Mono.just(ResponseEntity.ok().<Void>build()))
                .onErrorResume(e -> mapNotFound(e).map(r -> ResponseEntity.status(r.getStatusCode()).build()));
    }

    @DeleteMapping("/{id}")
    @RequirePermission(resource = "gofp-admin", action = "manage")
    public Mono<ResponseEntity<Void>> deleteProfile(@PathVariable UUID id) {
        return profileUseCase.deleteProfile(id)
                .then(Mono.just(ResponseEntity.noContent().<Void>build()))
                .onErrorResume(ResponseStatusException.class,
                        e -> Mono.just(ResponseEntity.status(e.getStatusCode()).<Void>build()))
                .onErrorResume(UnsupportedOperationException.class,
                        e -> Mono.just(ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).<Void>build()));
    }

    /**
     * Returns the full subscription state of a delivery person.
     *
     * Returns 404 if the delivery person has no subscription.
     */
    @GetMapping("/{id}/subscription")
    public Mono<ResponseEntity<SubscriptionStatusResponseDTO>> getSubscriptionStatus(
            @PathVariable UUID id,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return ownership.check(id, SelfOrAdmin.callerId(ctx), SelfOrAdmin.isAdmin(ctx))
                .then(Mono.defer(() -> subscriptionUseCase.getSubscriptionStatus(id)))
                .map(ResponseEntity::ok)
                .onErrorResume(this::mapNotFound);
    }

    private Mono<Boolean> isOwnerOrAdmin(UUID id, TntSecurityContext ctx) {
        return ownership.check(id, SelfOrAdmin.callerId(ctx), SelfOrAdmin.isAdmin(ctx))
                .thenReturn(true)
                .onErrorResume(org.springframework.security.access.AccessDeniedException.class, e -> Mono.just(false));
    }

    private <T> Mono<ResponseEntity<T>> mapNotFound(Throwable e) {
        if (e instanceof ResponseStatusException rse) {
            return Mono.just(ResponseEntity.status(rse.getStatusCode()).build());
        }
        if (e instanceof IllegalArgumentException iae) {
            String msg = iae.getMessage() != null ? iae.getMessage().toLowerCase() : "";
            if (msg.contains("not found")) {
                return Mono.just(ResponseEntity.notFound().build());
            }
            return Mono.just(ResponseEntity.badRequest().build());
        }
        return Mono.error(e);
    }
}
