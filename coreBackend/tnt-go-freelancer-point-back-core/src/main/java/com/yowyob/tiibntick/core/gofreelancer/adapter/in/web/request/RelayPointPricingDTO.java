package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RelayPointPricingDTO {
    @Min(0) private Double pricePerKg;
    @Min(0) private Double pricePerCbm;
    @Min(0) private Double pricePerDay;
    @Min(0) private Integer gracePeriodDays;
    @Min(0) private Double penaltyPerDay;
    @Min(0) private Double fragileSurcharge;
    @Min(0) private Double perishableSurcharge;
    @Min(0) private Double baseFee;
    /** No default here: a field left out of a PUT keeps its stored value ("FCFA" is the default of a first tariff). */
    @Size(max = TntInputLimits.SHORT_TEXT)
    private String currency;
}
