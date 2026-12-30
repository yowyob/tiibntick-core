package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AddressDTO;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.PacketDTO;
import java.util.UUID;
import lombok.Data;

@Data
public class AnnouncementRequestDTO {
    private UUID clientId;
    @Size(max = TntInputLimits.MEDIUM_TEXT)
    private String title;
    @Size(max = TntInputLimits.LONG_TEXT)
    private String description;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String recipientFirstName;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String recipientLastName;
    @Size(max = TntInputLimits.MEDIUM_TEXT)
    private String recipientEmail;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String recipientPhone;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String shipperFirstName;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String shipperLastName;
    @Size(max = TntInputLimits.MEDIUM_TEXT)
    private String shipperEmail;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String shipperPhone;
    private Double amount;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String currency;
    /**
     * FIXED_PRICE (default) or QUOTE_REQUEST.
     * FIXED → amount required; QUOTE → amount optional, freelancers propose on respond.
     */
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String pricingMode;
    @Size(max = TntInputLimits.IMAGE_DATA_URL)
    private String signatureUrl;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String paymentMethod;
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String transportMethod;
    private Double distance;
    private Integer duration;
    private Boolean autoPublish;
    private UUID destinationRelayPointId;
    private Double logisticsPrice;

    /**
     * Type de véhicule souhaité par le client (optionnel).
     * Valeurs acceptées : BIKE, MOTORBIKE, SCOOTER, CAR, VAN, TRUCK.
     * Si null ou absent → tous les types sont acceptés.
     */
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String requiredVehicleType;

    /**
     * Urgence de la livraison (optionnelle) : STANDARD (défaut), EXPRESS, SAME_DAY ou SCHEDULED.
     * {@code NORMAL}, ancienne valeur Go, reste accepté comme synonyme de STANDARD.
     */
    @Size(max = TntInputLimits.MEDIUM_TEXT)
    private String urgency;

    private AddressDTO pickupAddress;
    private AddressDTO deliveryAddress;
    @jakarta.validation.Valid
    private PacketDTO packet;
}
