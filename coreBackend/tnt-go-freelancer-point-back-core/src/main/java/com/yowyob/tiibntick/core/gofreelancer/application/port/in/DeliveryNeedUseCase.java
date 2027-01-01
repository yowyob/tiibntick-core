package com.yowyob.tiibntick.core.gofreelancer.application.port.in;

import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.DeliveryNeedRequestDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.DeliveryNeedResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response.FreelancerCandidateDTO;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Cas d'usage du besoin de livraison.
 *
 * <p><strong>{@code callerId}.</strong> Les opérations qui exposent ou modifient le besoin
 * d'un utilisateur reçoivent l'identité de l'appelant, résolue par l'adaptateur web depuis
 * {@code TntSecurityContext#userId()} via {@code @CurrentUser}. Elle est {@code null} quand
 * le contexte est absent (profil local {@code tnt.auth.allow-anonymous-context=true}) ; avec
 * la garde active ({@code tnt.gofp.ownership-guard.enabled=true}), un {@code callerId == null}
 * lève {@code AccessDeniedException} — cf. {@code DeliveryNeedApplicationService#resolveOwner}.
 *
 * <p>L'identité circule en paramètre plutôt qu'être lue depuis un contexte réactif au fond du
 * service : le port reste explicite sur ce dont il a besoin, et testable sans pile Spring Security.
 */
public interface DeliveryNeedUseCase {
    Mono<DeliveryNeedResponseDTO> createDeliveryNeed(DeliveryNeedRequestDTO request, UUID callerId);
    Mono<DeliveryNeedResponseDTO> getDeliveryNeed(UUID id, UUID callerId);
    Flux<DeliveryNeedResponseDTO> getDeliveryNeedsByUserId(UUID userId, UUID callerId);
    Mono<Void> deleteDeliveryNeed(UUID id, UUID callerId);
    Flux<FreelancerCandidateDTO> getCandidatesWithPricing(UUID deliveryNeedId, UUID callerId);
    Mono<DeliveryNeedResponseDTO> assignFreelancer(UUID deliveryNeedId, UUID freelancerId, UUID callerId);

    /**
     * D-423 — a relay point dispatches one of <em>its own</em> drivers on a need it just created for its owner: the courier
     * is elected at once (no application, no invitation). The caller has already checked that the courier belongs to
     * the point and is available; here the need's owner and the courier's eligibility are checked again.
     */
    default Mono<DeliveryNeedResponseDTO> dispatchFreelancer(UUID deliveryNeedId, UUID freelancerId, UUID ownerId) {
        return Mono.error(new UnsupportedOperationException("dispatchFreelancer"));
    }

    /** Lot C-52 — staff may assign anyone; a client only a courier who applied (409 otherwise). */
    Mono<DeliveryNeedResponseDTO> assignFreelancer(UUID deliveryNeedId, UUID freelancerId, UUID callerId,
                                                   boolean callerIsStaff);

    /**
     * Lot C-54 — indicative platform price, for the calling courier's vehicle, of the parcel behind an
     * open announcement (shown above the price field of "Apply"; not a ceiling).
     */
    record PlatformPrice(java.util.UUID announcementId, String vehicleType, String vehicleCategory,
                         double totalPrice, String currency, String breakdown) { }

    default reactor.core.publisher.Mono<PlatformPrice> platformPriceForCourier(java.util.UUID announcementId,
                                                                               java.util.UUID callerUserId) {
        return reactor.core.publisher.Mono.error(new UnsupportedOperationException("platform price"));
    }
}
