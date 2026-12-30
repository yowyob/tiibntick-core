package com.yowyob.tiibntick.core.marketback.application.service;

import com.yowyob.tiibntick.core.marketback.application.port.in.result.ServiceOfferResponse;
import com.yowyob.tiibntick.core.marketback.domain.model.OfferAvailability;
import com.yowyob.tiibntick.core.marketback.domain.model.PricingRules;
import com.yowyob.tiibntick.core.marketback.domain.model.ServiceConstraints;
import com.yowyob.tiibntick.core.marketback.domain.model.ServiceOffer;

/** The one mapping of a {@link ServiceOffer} to its response, shared by the offer and search services (LMA-032). */
final class ServiceOfferResponses {

    private ServiceOfferResponses() {
    }

    static ServiceOfferResponse of(ServiceOffer o) {
        PricingRules pricing = o.getPricingRules();
        ServiceConstraints constraints = o.getServiceConstraints();
        OfferAvailability availability = o.getAvailability();
        return new ServiceOfferResponse(
                o.getId().value(), o.getListingId().value(), o.getProviderId(),
                o.getName(), o.getDescription(), o.getServiceType(), o.getStatus(),
                pricing != null && pricing.basePrice() != null ? pricing.basePrice().amount() : 0L,
                pricing != null && pricing.perKmRate() != null ? pricing.perKmRate().amount() : 0L,
                pricing != null && pricing.perKgRate() != null ? pricing.perKgRate().amount() : 0L,
                pricing != null && pricing.minimumPrice() != null ? pricing.minimumPrice().amount() : 0L,
                constraints != null ? constraints.maxWeightKg() : 0,
                constraints != null ? constraints.maxDistanceKm() : 0,
                constraints != null && constraints.acceptsFragile(),
                constraints != null && constraints.acceptsPerishable(),
                availability != null && availability.expressAvailable(),
                availability != null && availability.sameDayAvailable(),
                o.getCreatedAt(), o.getUpdatedAt());
    }
}
