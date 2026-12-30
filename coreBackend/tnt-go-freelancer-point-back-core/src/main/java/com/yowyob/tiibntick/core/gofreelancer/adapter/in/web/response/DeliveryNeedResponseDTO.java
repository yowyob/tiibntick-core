package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response;

import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AddressDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.PacketDTO;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.deliveryNeed.DeliveryNeedStatus;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Réponse d'un besoin de livraison.
 *
 * <p><strong>Les trois identifiants et les trois objets coexistent volontairement.</strong>
 * {@code packetId}, {@code pickupAddressId} et {@code deliveryAddressId} restent émis tels quels
 * pour les consommateurs existants (front web) ; {@code packet}, {@code pickupAddress} et
 * {@code deliveryAddress} sont ajoutés pour que le mobile n'ait pas à rappeler
 * {@code GET /api/addresses/{id}} par besoin — et parce qu'aucun endpoint {@code GET} colis
 * n'existe, le colis n'était tout simplement pas lisible autrement.
 *
 * <p>Les trois objets sont {@code null} quand l'identifiant correspondant est {@code null}
 * (colis optionnel) ou quand la ligne référencée est introuvable : l'enrichissement dégrade,
 * il n'échoue pas — un besoin reste lisible même si son adresse a été supprimée.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryNeedResponseDTO {
    private UUID id;
    private UUID userId;
    private UUID packetId;
    private UUID pickupAddressId;
    private UUID deliveryAddressId;
    /** Adresse d'enlèvement résolue, même forme que {@code GET /api/addresses/{id}}. */
    private AddressDTO pickupAddress;
    /** Adresse de livraison résolue, même forme que {@code GET /api/addresses/{id}}. */
    private AddressDTO deliveryAddress;
    /** Colis résolu depuis la table {@code packets} ; {@code null} si le besoin n'en porte pas. */
    private PacketDTO packet;
    private String title;
    private String description;
    private DeliveryNeedStatus status;
    /** QO-9: {@code DELIVERED} or {@code FAILED} when {@code status} is {@code COMPLETED}, otherwise absent. */
    private String outcome;
    private Integer duration;
    private String signatureUrl;
    private String paymentMethod;
    private String transportMethod;
    /** Lot C-54 — moto, tricycle, taxi, camion, bus (or the core type names); absent / "ANY" = any vehicle. */
    private String requiredVehicleType;
    private Double distance;
    private UUID deliveryId;
    /** Freelancer retenu par le client (null tant que le besoin est PENDING). */
    private UUID assignedFreelancerId;
    /**
     * Annonce {@code QUOTE_REQUEST} publiée pour ce besoin (visible des livreurs de la
     * zone), ou {@code null} si le besoin n'a pas d'annonce.
     */
    private UUID announcementId;
    private Instant createdAt;
    private Instant updatedAt;
    private java.time.LocalDateTime pickupDeadline;

    // Lot C-56 — contacts saisis par l'expéditeur, et le prix du livreur élu (tarif de la livraison).
    private String senderFirstName;
    private String senderLastName;
    private String senderPhone;
    private String recipientFirstName;
    private String recipientLastName;
    private String recipientPhone;
    /** D-314 — SELF, ACCOUNT, EXTERNAL, SURPRISE_DISCREET, SURPRISE_SILENT or NO_CONTACT (read from the contacts for an older need). */
    private String recipientMode;
    /** D-314 — the chosen account (mode ACCOUNT). */
    private UUID recipientUserId;
    /** D-314 — surprise only: from when the recipient may be told. */
    private Instant revealAt;
    /** D-314 — surprise only: the gift message. */
    private String giftMessage;
    private String recipientLanguage;
    private Double agreedPrice;
    /** Lot C-56 — nom réel du livreur élu (absent s'il n'en a pas encore). */
    private String assignedCourierName;
}
