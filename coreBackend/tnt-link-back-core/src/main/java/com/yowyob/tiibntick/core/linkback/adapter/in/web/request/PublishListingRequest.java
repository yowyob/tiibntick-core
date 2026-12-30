package com.yowyob.tiibntick.core.linkback.adapter.in.web.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryUrgency;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.DeliveryAddress;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.PackageSpecification;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.RecipientInfo;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * A board entry. {@code kind} is TRANSPORT (then the parcel, the two addresses, the recipient and the urgency are
 * required) or STORAGE (then the place and the number of days are required). The price is the amount offered for a
 * transport, the asking price for a storage.
 *
 * @param allocation      AUCTION (default) or FIRST_COME
 * @param lifetimeMinutes how long the entry lives (15 minutes to 30 days); defaults to 24 h for transport, 7 days for storage
 * @param radiusKm        how far from its place the entry is shown (0.5 to 200 km, default 10)
 */
public record PublishListingRequest(
        @Size(max = TntInputLimits.SHORT_TEXT) @NotBlank String kind,
        @Size(max = TntInputLimits.MEDIUM_TEXT) @NotBlank String title,
        @Size(max = TntInputLimits.LONG_TEXT) String description,
        @NotNull @DecimalMin("1") BigDecimal price,
        @Size(max = TntInputLimits.SHORT_TEXT) @NotBlank String currency,
        @Size(max = TntInputLimits.MEDIUM_TEXT) String allocation,
        @Min(15) @Max(43_200) Integer lifetimeMinutes,
        Double radiusKm,
        // transport
        PackageSpecification packageSpec,
        DeliveryAddress pickupAddress,
        DeliveryAddress deliveryAddress,
        RecipientInfo recipient,
        DeliveryUrgency urgency,
        @Size(max = TntInputLimits.SHORT_TEXT) String requiredVehicleType,
        // storage
        @DecimalMin("-90") @DecimalMax("90") Double latitude,
        @DecimalMin("-180") @DecimalMax("180") Double longitude,
        @Min(1) @Max(365) Integer storageDays
) {
}
