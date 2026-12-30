package com.yowyob.tiibntick.core.delivery.adapter.in.web.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.CreateDeliveryAnnouncementCommand;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.AnnouncementPricingMode;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryUrgency;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.AnnouncementDetails;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.DeliveryAddress;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.GeoCoordinates;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.PackageSpecification;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.RecipientInfo;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.SenderInfo;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * HTTP request body for creating a new delivery announcement.
 *
 * @author MANFOUO Braun
 */
public record CreateAnnouncementRequest(

        @NotNull UUID clientId,
        @Size(max = TntInputLimits.MEDIUM_TEXT) @NotBlank String title,
        @Size(max = TntInputLimits.LONG_TEXT) String description,
        @DecimalMin("1") BigDecimal offeredAmount,
        @Size(max = TntInputLimits.SHORT_TEXT) @NotBlank String currency,
        AnnouncementPricingMode pricingMode,

        // Package
        @NotNull @Positive double weightKg,
        @NotNull @Positive double widthCm,
        @NotNull @Positive double heightCm,
        @NotNull @Positive double lengthCm,
        boolean fragile,
        boolean perishable,
        @Size(max = TntInputLimits.LONG_TEXT) String packageDescription,

        // Pickup
        String pickupStreet,
        @Size(max = TntInputLimits.MEDIUM_TEXT) String pickupLandmark,
        @Size(max = TntInputLimits.MEDIUM_TEXT) @NotBlank String pickupDistrict,
        @Size(max = TntInputLimits.SHORT_TEXT) @NotBlank String pickupCity,
        @NotNull double pickupLatitude,
        @NotNull double pickupLongitude,

        // Delivery
        String deliveryStreet,
        @Size(max = TntInputLimits.MEDIUM_TEXT) String deliveryLandmark,
        @Size(max = TntInputLimits.MEDIUM_TEXT) @NotBlank String deliveryDistrict,
        @Size(max = TntInputLimits.SHORT_TEXT) @NotBlank String deliveryCity,
        @NotNull double deliveryLatitude,
        @NotNull double deliveryLongitude,

        // Recipient
        @NotBlank String recipientName,
        @Size(max = TntInputLimits.SHORT_TEXT) @NotBlank String recipientPhone,
        @Size(max = TntInputLimits.SHORT_TEXT) String recipientAltPhone,

        @NotNull DeliveryUrgency urgency,

        // Optional complements (all nullable; absent = not specified)
        String recipientEmail,
        @Size(max = TntInputLimits.SHORT_TEXT) String senderName,
        @Size(max = TntInputLimits.SHORT_TEXT) String senderPhone,
        @Size(max = TntInputLimits.MEDIUM_TEXT) String senderEmail,
        @Size(max = TntInputLimits.SHORT_TEXT) String requiredVehicleType,
        @Size(max = TntInputLimits.SHORT_TEXT) String paymentMethod,
        @Size(max = TntInputLimits.SHORT_TEXT) String transportMethod,
        BigDecimal distanceKm,
        Integer estimatedDurationMin,
        UUID destinationHubId,
        @Size(max = TntInputLimits.IMAGE_DATA_URL) String handoverSignatureRef,
        BigDecimal serviceFee,
        @Size(max = TntInputLimits.SHORT_TEXT) String originRefType,
        UUID originRefId,
        /** D-368: optional declared value of the goods, in the platform currency. */
        @DecimalMin("0") BigDecimal declaredValue
) {

    public CreateDeliveryAnnouncementCommand toCommand(UUID tenantId) {
        PackageSpecification spec = new PackageSpecification(
                weightKg, widthCm, heightCm, lengthCm, fragile, perishable, packageDescription, null, null,
                declaredValue);

        DeliveryAddress pickup = new DeliveryAddress(pickupStreet, pickupLandmark,
                pickupDistrict, pickupCity, "CM",
                new GeoCoordinates(pickupLatitude, pickupLongitude));

        DeliveryAddress delivery = new DeliveryAddress(deliveryStreet, deliveryLandmark,
                deliveryDistrict, deliveryCity, "CM",
                new GeoCoordinates(deliveryLatitude, deliveryLongitude));

        RecipientInfo recipient = new RecipientInfo(recipientName, recipientPhone, recipientAltPhone, recipientEmail);

        AnnouncementPricingMode mode = pricingMode != null
                ? pricingMode : AnnouncementPricingMode.FIXED_PRICE;

        return new CreateDeliveryAnnouncementCommand(tenantId, clientId, title, description,
                offeredAmount, currency, mode, spec, pickup, delivery, recipient, urgency, null,
                new SenderInfo(senderName, senderPhone, senderEmail),
                new AnnouncementDetails(requiredVehicleType, paymentMethod, transportMethod, distanceKm,
                        estimatedDurationMin, destinationHubId, handoverSignatureRef, serviceFee,
                        originRefType, originRefId));
    }
}
